package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.engine.StudyPlannerEngine
import com.example.data.model.StudyPlanItem
import com.example.data.model.StudyPlanUi
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiRepository {
    val isLiveAiEnabled: Boolean
    suspend fun askTutorStream(
        prompt: String,
        language: String,
        imageUri: String?,
        gradeClass: Int,
        board: String,
        subject: String = "All",
        chapter: String = "",
        mode: String = "STEP_BY_STEP",
        onPartialText: (String) -> Unit
    ): Result<AiTutorReply>

    suspend fun generateStudyPlan(
        gradeClass: Int,
        board: String,
        subjects: List<String>,
        examDateKey: String,
        dailyHours: Double,
        weakTopics: List<String> = emptyList()
    ): Result<StudyPlanUi>
}

data class AiTutorReply(
    val text: String,
    val isPlaceholder: Boolean = false,
    val followUpPrompts: List<String> = emptyList()
)

class FirebaseAiRepository(private val appContext: Context) : AiRepository {
    override val isLiveAiEnabled: Boolean = true

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are EduLift AI, a helpful 24/7 personal tutor for Indian school students (Class 6 to 12, CBSE, ICSE, and State Boards). " +
                        "Provide clear step-by-step solutions, highlight key formulas and SI units, use simple everyday analogies when explaining tough topics, " +
                        "generate accurate practice MCQs when asked, and respond strictly in the language requested by the user (English or Hindi)."
                )
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val studyPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "sessions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "dayNumber" to Schema.integer(description = "1-based day index"),
                            "subject" to Schema.string(description = "Subject name"),
                            "topic" to Schema.string(description = "Specific chapter or topic to study"),
                            "durationHours" to Schema.double(description = "Study duration in hours, e.g. 1.5"),
                            "priority" to Schema.enumeration(values = listOf("HIGH", "MEDIUM", "REVISION"))
                        )
                    ),
                    description = "Ordered list of daily study sessions for the next 7 to 14 days"
                )
            )
        )
    }

    private fun createStudyPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryPlanModel by lazy {
        createStudyPlanModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackPlanModel by lazy {
        createStudyPlanModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun decodeScaledBitmap(uriString: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val maxSide = 1024
                val scale = minOf(1f, maxSide.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
                if (scale < 1f) {
                    Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
                } else raw
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not decode attached image URI", e)
            null
        }
    }

    override suspend fun askTutorStream(
        prompt: String,
        language: String,
        imageUri: String?,
        gradeClass: Int,
        board: String,
        subject: String,
        chapter: String,
        mode: String,
        onPartialText: (String) -> Unit
    ): Result<AiTutorReply> {
        return try {
            val bitmap = imageUri?.let { decodeScaledBitmap(it) }
            val modeInstruction = when (mode) {
                "SIMPLE_EXAMPLE" -> "Explain the concept in very simple words with 1-2 relatable real-life examples."
                "PRACTICE_QS" -> "Generate 3 board-exam style practice questions (MCQ/short) with hints and answer key at the end."
                "CONCEPT_DEEP" -> "Give structured chapter-wise study notes with formulas, SI units, and common exam mistakes."
                else -> "Provide a clear step-by-step solution highlighting formulas and reasoning."
            }
            val contextHeader = buildString {
                append("Student Profile: Class $gradeClass, $board Board.\n")
                if (subject.isNotBlank() && subject != "All") append("Subject: $subject.\n")
                if (chapter.isNotBlank()) append("Chapter Focus: $chapter.\n")
                append("Tutor Mode: $modeInstruction\n")
                append("Response Language: $language.\n")
                append("Question: $prompt")
            }
            val fullPrompt = content {
                if (bitmap != null) image(bitmap)
                text(contextHeader)
            }
            val finalText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartialText(buffer.toString())
                    }
                }
                buffer.toString()
            }

            if (finalText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response. Please try again."))
            }

            val followUps = if (language.equals("Hindi", ignoreCase = true)) {
                listOf("इसे और आसान उदाहरण से समझाएं", "एक हल उदाहरण दें", "3 अभ्यास प्रश्न बनाएं")
            } else {
                listOf("Explain with a simple example", "Show step-by-step proof", "Generate 3 practice MCQs")
            }
            Result.success(AiTutorReply(text = finalText, isPlaceholder = false, followUpPrompts = followUps))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI tutor generation timed out", e)
            Result.failure(Exception("AI response timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic generation failed", e)
            Result.failure(e)
        }
    }

    override suspend fun generateStudyPlan(
        gradeClass: Int,
        board: String,
        subjects: List<String>,
        examDateKey: String,
        dailyHours: Double,
        weakTopics: List<String>
    ): Result<StudyPlanUi> {
        return try {
            val daysLeft = StudyPlannerEngine.calculateDaysRemaining(examDateKey)
            val safeSubjects = subjects.ifEmpty { listOf("Mathematics", "Physics", "Chemistry") }
            val promptText = buildString {
                append("Create a realistic, balanced study timetable for a Class $gradeClass ($board Board) student.\n")
                append("Subjects: ${safeSubjects.joinToString(", ")}.\n")
                append("Days until exam: $daysLeft. Daily available hours: $dailyHours.\n")
                if (weakTopics.isNotEmpty()) {
                    append("Prioritize these weak topics early: ${weakTopics.take(6).joinToString(", ")}.\n")
                }
                append("Generate between 10 and 16 actionable sessions spanning dayNumber 1 to ${daysLeft.coerceIn(5, 10)}. Keep topic names concise (under 6 words).")
            }

            val jsonString = runWithFallback(
                primary = primaryPlanModel,
                fallback = fallbackPlanModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptText).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty study plan."))
            }

            val root = JSONObject(jsonString)
            val sessions = root.getJSONArray("sessions")
            val cal = Calendar.getInstance()
            val displayFmt = SimpleDateFormat("dd MMM", Locale.US)

            val items = (0 until sessions.length()).map { idx ->
                val obj = sessions.getJSONObject(idx)
                val dayNum = obj.optInt("dayNumber", 1).coerceIn(1, 30)
                val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayNum - 1) }
                StudyPlanItem(
                    id = "ai_${dayNum}_${idx}_${UUID.randomUUID().toString().take(6)}",
                    dayNumber = dayNum,
                    dateLabel = displayFmt.format(dayCal.time),
                    subject = obj.optString("subject", safeSubjects.first()),
                    topic = obj.optString("topic", "Chapter Revision"),
                    durationHours = obj.optDouble("durationHours", 1.0).coerceIn(0.5, 4.0),
                    completed = false,
                    priority = obj.optString("priority", "HIGH")
                )
            }

            Result.success(
                StudyPlanUi(
                    gradeClass = gradeClass,
                    subjects = safeSubjects,
                    examDateKey = examDateKey,
                    daysRemaining = daysLeft,
                    dailyHours = dailyHours,
                    items = items,
                    generatedByAi = true
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI study plan timed out", e)
            Result.failure(Exception("AI planner timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI study plan generation failed", e)
            Result.failure(e)
        }
    }
}
