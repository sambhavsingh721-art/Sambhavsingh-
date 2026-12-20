package com.example.data.eduask

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

interface EduAskAiAdapter {
    val isLiveAiEnabled: Boolean
    fun streamTurn(request: EduAskStreamRequest): Flow<EduAskStreamEvent>
}

/**
 * Production Firebase AI Logic streaming adapter emitting exact EduAskStreamEvent discriminated unions.
 * Uses split-timeout failover (gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL) and preserves
 * cooperative cancellation so Stop/Abort persists partial tokens cleanly.
 */
class FirebaseEduAskAiAdapter(private val appContext: Context) : EduAskAiAdapter {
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
                text(EduAskSystemPrompt.CORE_BEHAVIOR)
            }
        )

    private val primaryModel by lazy { createModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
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
            Log.w("EduAskAi", "Could not decode attached image URI", e)
            null
        }
    }

    private fun toGeminiHistory(history: List<EduAskMessageUi>): List<Content> =
        history.map { msg ->
            content(role = if (msg.role == EduAskRole.USER) "user" else "model") {
                text(msg.content)
            }
        }

    override fun streamTurn(request: EduAskStreamRequest): Flow<EduAskStreamEvent> = flow {
        val startedAtMs = System.currentTimeMillis()
        var seq = 0
        var activeModelId = PRIMARY_MODEL
        val accumulated = StringBuilder()

        EduAskLogger.log(
            level = "INFO",
            event = "stream_start",
            requestId = request.requestId,
            traceId = request.traceId,
            userId = request.userId,
            conversationId = request.threadId,
            streamId = request.streamId,
            extra = mapOf("mode" to request.mode.name, "difficulty" to request.difficulty.name)
        )

        emit(
            EduAskStreamEvent.Meta(
                streamId = request.streamId,
                conversationId = request.threadId,
                userMessageId = request.userMessageId,
                assistantMessageId = request.assistantMessageId,
                branchIndex = request.branchIndex,
                modelId = activeModelId,
                mode = request.mode,
                difficulty = request.difficulty
            )
        )
        emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.QUEUED))

        // Emit grounded library retrieval tool call + verified citations
        emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.RETRIEVING))
        val toolCallId = "tc_${UUID.randomUUID().toString().take(8)}"
        emit(
            EduAskStreamEvent.ToolCall(
                streamId = request.streamId,
                messageId = request.assistantMessageId,
                callId = toolCallId,
                name = "study_library_search",
                status = ToolCallStatus.RUNNING,
                summary = "Searching EduLift notes & PYQs…"
            )
        )
        request.citations.forEach { c ->
            emit(
                EduAskStreamEvent.Citation(
                    streamId = request.streamId,
                    messageId = request.assistantMessageId,
                    index = c.index,
                    documentId = c.documentId,
                    chunkId = c.chunkId,
                    title = c.title,
                    subject = c.subject,
                    chapter = c.chapter,
                    page = c.page,
                    score = c.score,
                    quote = c.quote,
                    spanStart = c.spanStart,
                    spanEnd = c.spanEnd
                )
            )
        }
        emit(
            EduAskStreamEvent.ToolCall(
                streamId = request.streamId,
                messageId = request.assistantMessageId,
                callId = toolCallId,
                name = "study_library_search",
                status = ToolCallStatus.SUCCEEDED,
                summary = if (request.citations.isEmpty()) "No local note match — answering from Gemini reasoning"
                else "Verified ${request.citations.size} reference snippet(s)"
            )
        )

        emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.THINKING))
        val citationsBlock = EduAskRetriever.formatSnippetsForPrompt(request.citations)
        val promptText = EduAskSystemPrompt.buildTurnContext(request, citationsBlock)
        val bitmap = request.imageUri?.let { decodeScaledBitmap(it) }
        val userContent = content("user") {
            if (bitmap != null) image(bitmap)
            text(promptText)
        }
        val historyContent = toGeminiHistory(request.history)
        val inputTokens = TokenCostEstimator.estimateTokens(
            EduAskSystemPrompt.CORE_BEHAVIOR + promptText + request.history.joinToString(" ") { it.content }
        ) + if (bitmap != null) 258 else 0

        suspend fun streamFromModel(model: GenerativeModel, modelId: String, timeoutMs: Long) {
            activeModelId = modelId
            withTimeout(timeoutMs) {
                var emittedDrafting = false
                val chat = if (historyContent.isNotEmpty()) model.startChat(historyContent) else null
                val stream = if (chat != null) chat.sendMessageStream(userContent) else model.generateContentStream(userContent)
                stream.collect { chunk ->
                    currentCoroutineContext().ensureActive()
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        if (!emittedDrafting) {
                            emittedDrafting = true
                            emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.DRAFTING))
                        }
                        seq += 1
                        accumulated.append(delta)
                        emit(
                            EduAskStreamEvent.Delta(
                                streamId = request.streamId,
                                messageId = request.assistantMessageId,
                                seq = seq,
                                text = delta
                            )
                        )
                    }
                }
            }
        }

        try {
            try {
                streamFromModel(primaryModel, PRIMARY_MODEL, PRIMARY_TIMEOUT_MS)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (accumulated.isNotEmpty()) throw e
                Log.w("EduAskAi", "Primary timed out; failing over to $FALLBACK_MODEL", e)
                streamFromModel(fallbackModel, FALLBACK_MODEL, FALLBACK_TIMEOUT_MS)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (accumulated.isNotEmpty() || !isTransientFailure(e)) throw e
                Log.w("EduAskAi", "Primary hit transient error; failing over to $FALLBACK_MODEL", e)
                streamFromModel(fallbackModel, FALLBACK_MODEL, FALLBACK_TIMEOUT_MS)
            }

            if (accumulated.isBlank()) {
                emit(
                    EduAskStreamEvent.Error(
                        streamId = request.streamId,
                        code = EduAskErrorCode.EMPTY_RESPONSE,
                        message = "Model returned an empty response. Please retry.",
                        retryable = true,
                        partialSaved = false
                    )
                )
                return@flow
            }

            // Emit Study Sheet / Practice Sheet Artifact patch when in artifact-producing modes
            if (request.mode == EduAskMode.ARTIFACT_NOTES || request.mode == EduAskMode.PRACTICE_QS) {
                emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.ARTIFACT_EDITING))
                emit(
                    EduAskStreamEvent.ArtifactPatch(
                        streamId = request.streamId,
                        artifactId = "art_${request.assistantMessageId.take(12)}",
                        baseVersion = 0,
                        nextVersion = 1,
                        format = "MARKDOWN",
                        title = if (request.mode == EduAskMode.ARTIFACT_NOTES) {
                            "${request.subject.takeIf { it != "All" } ?: "EduAsk"} Study Sheet"
                        } else {
                            "${request.subject.takeIf { it != "All" } ?: "EduAsk"} Practice Set"
                        },
                        unifiedDiffOrContent = accumulated.toString()
                    )
                )
            }

            emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.VERIFYING))
            val outTokens = TokenCostEstimator.estimateTokens(accumulated.toString())
            val reasoningTokens = if (activeModelId == PRIMARY_MODEL) (outTokens * 0.25).toInt() else 0
            val costUsd = TokenCostEstimator.estimateCostUsd(activeModelId, inputTokens, outTokens, reasoningTokens)
            val latencyMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(1L)

            emit(
                EduAskStreamEvent.Usage(
                    streamId = request.streamId,
                    messageId = request.assistantMessageId,
                    inputTokens = inputTokens,
                    outputTokens = outTokens,
                    reasoningTokens = reasoningTokens,
                    estimatedCostUsd = costUsd,
                    latencyMs = latencyMs
                )
            )
            emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.DONE))
            emit(EduAskStreamEvent.Done(request.streamId, request.assistantMessageId, FinishReason.STOP))

            EduAskLogger.log(
                level = "INFO",
                event = "stream_complete",
                requestId = request.requestId,
                traceId = request.traceId,
                userId = request.userId,
                conversationId = request.threadId,
                streamId = request.streamId,
                extra = mapOf("model" to activeModelId, "latency_ms" to latencyMs.toString(), "out_tokens" to outTokens.toString())
            )
        } catch (e: TimeoutCancellationException) {
            emit(
                EduAskStreamEvent.Error(
                    streamId = request.streamId,
                    code = EduAskErrorCode.TIMEOUT,
                    message = "Generation timed out. Saved any streamed text so you can resume.",
                    retryable = true,
                    partialSaved = accumulated.isNotEmpty()
                )
            )
        } catch (e: CancellationException) {
            emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.ABORTED))
            emit(EduAskStreamEvent.Done(request.streamId, request.assistantMessageId, FinishReason.ABORT))
            throw e
        } catch (e: Exception) {
            val rawMsg = e.localizedMessage ?: e.message.orEmpty()
            val code = when {
                "app check" in rawMsg.lowercase() || "403" in rawMsg -> EduAskErrorCode.APP_CHECK_DENIED
                e is QuotaExceededException || "429" in rawMsg -> EduAskErrorCode.QUOTA_EXCEEDED
                "network" in rawMsg.lowercase() || "unable to resolve" in rawMsg.lowercase() -> EduAskErrorCode.NETWORK_DROPPED
                else -> EduAskErrorCode.UNKNOWN
            }
            EduAskLogger.log(
                level = "ERROR",
                event = "stream_error",
                requestId = request.requestId,
                traceId = request.traceId,
                userId = request.userId,
                conversationId = request.threadId,
                streamId = request.streamId,
                extra = mapOf("code" to code.name, "error" to rawMsg.take(180))
            )
            emit(
                EduAskStreamEvent.Error(
                    streamId = request.streamId,
                    code = code,
                    message = rawMsg.ifBlank { "Unable to reach Gemini AI. Please retry." },
                    retryable = code != EduAskErrorCode.APP_CHECK_DENIED,
                    partialSaved = accumulated.isNotEmpty()
                )
            )
        }
    }
}

/**
 * Honest pre-publish Preview Mode adapter: runs real local retrieval + citations
 * without inventing fake AI answers when the user is signed out.
 */
class PreviewEduAskAiAdapter : EduAskAiAdapter {
    override val isLiveAiEnabled: Boolean = false

    override fun streamTurn(request: EduAskStreamRequest): Flow<EduAskStreamEvent> = flow {
        emit(
            EduAskStreamEvent.Meta(
                streamId = request.streamId,
                conversationId = request.threadId,
                userMessageId = request.userMessageId,
                assistantMessageId = request.assistantMessageId,
                branchIndex = request.branchIndex,
                modelId = "preview-rag-only",
                mode = request.mode,
                difficulty = request.difficulty
            )
        )
        emit(EduAskStreamEvent.Phase(request.streamId, StreamPhase.RETRIEVING))
        val callId = "tc_preview_${UUID.randomUUID().toString().take(6)}"
        emit(
            EduAskStreamEvent.ToolCall(
                streamId = request.streamId,
                messageId = request.assistantMessageId,
                callId = callId,
                name = "study_library_search",
                status = ToolCallStatus.RUNNING,
                summary = "Checking EduLift study notes locally…"
            )
        )
        request.citations.forEach { c ->
            emit(
                EduAskStreamEvent.Citation(
                    streamId = request.streamId,
                    messageId = request.assistantMessageId,
                    index = c.index,
                    documentId = c.documentId,
                    chunkId = c.chunkId,
                    title = c.title,
                    subject = c.subject,
                    chapter = c.chapter,
                    page = c.page,
                    score = c.score,
                    quote = c.quote,
                    spanStart = c.spanStart,
                    spanEnd = c.spanEnd
                )
            )
        }
        emit(
            EduAskStreamEvent.ToolCall(
                streamId = request.streamId,
                messageId = request.assistantMessageId,
                callId = callId,
                name = "study_library_search",
                status = ToolCallStatus.SUCCEEDED,
                summary = "Found ${request.citations.size} local reference(s)"
            )
        )
        emit(
            EduAskStreamEvent.Error(
                streamId = request.streamId,
                code = EduAskErrorCode.AUTH_REQUIRED,
                message = "Sign in with Google to activate live Gemini AI streaming for EduAsk. Your verified library references above are already linked.",
                retryable = false,
                partialSaved = false
            )
        )
    }
}
