package com.example.data.engine

import com.example.data.model.StudyPlanItem
import com.example.data.model.StudyPlanUi
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max

object StudyPlannerEngine {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFmt = SimpleDateFormat("dd MMM", Locale.US)

    val defaultTopicsBySubject: Map<String, List<String>> = mapOf(
        "Mathematics" to listOf("Real Numbers & Polynomials", "Quadratic Equations", "Trigonometry Identities", "Triangles & Similarity", "Statistics & Probability"),
        "Physics" to listOf("Light - Reflection & Refraction", "Human Eye & Optics", "Electricity & Ohm's Law", "Magnetic Effects of Current", "Kinematics & Laws of Motion"),
        "Chemistry" to listOf("Chemical Reactions & Equations", "Acids, Bases & Salts", "Metals & Non-Metals", "Carbon & Its Compounds", "Periodic Classification"),
        "Biology" to listOf("Life Processes", "Control & Coordination", "How Do Organisms Reproduce", "Heredity & Evolution", "Our Environment"),
        "English" to listOf("Reading Comprehension Practice", "Formal Letters & Analytical Para", "Grammar Error Correction", "Literature Prose Summaries", "Poetry Devices & Themes"),
        "Social Science" to listOf("Nationalism in Europe & India", "Resources & Agriculture", "Federalism & Political Parties", "Money, Credit & Globalisation", "Map Skills Revision"),
        "Accountancy" to listOf("Accounting Equations & Journal", "Trial Balance & BRS", "Partnership Fundamentals", "Company Share Capital", "Financial Statement Ratios"),
        "Economics" to listOf("Demand & Supply Elasticity", "National Income Accounting", "Money & Banking System", "Government Budget", "Indian Economic Reforms"),
        "History" to listOf("Indus Valley & Ancient India", "Mughal Administration", "1857 Revolt & Freedom Struggle", "World Wars & Cold War", "Constitution Framing")
    )

    fun defaultExamDateKey(daysAhead: Int = 30): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        return dateFmt.format(cal.time)
    }

    fun calculateDaysRemaining(examDateKey: String): Int {
        return try {
            val target = dateFmt.parse(examDateKey) ?: return 30
            val today = dateFmt.parse(dateFmt.format(Date())) ?: Date()
            val diffMs = target.time - today.time
            ceil(diffMs / 86_400_000.0).toInt().coerceIn(1, 365)
        } catch (_: Exception) {
            30
        }
    }

    fun generateLocalSchedule(
        gradeClass: Int,
        subjects: List<String>,
        examDateKey: String,
        dailyHours: Double,
        weakTopics: List<String> = emptyList()
    ): StudyPlanUi {
        val safeSubjects = subjects.ifEmpty { listOf("Mathematics", "Physics", "Chemistry") }
        val daysLeft = calculateDaysRemaining(examDateKey)
        val hoursPerSession = (dailyHours / 2.0).coerceIn(0.5, 3.0)
        val sessionsPerDay = if (dailyHours >= 4.0) 3 else if (dailyHours >= 2.0) 2 else 1

        val topicPool = mutableListOf<Pair<String, String>>()
        weakTopics.forEach { raw ->
            val parts = raw.split(":", limit = 2)
            val subj = parts.getOrNull(0)?.trim().takeUnless { it.isNullOrBlank() } ?: safeSubjects.first()
            val ch = parts.getOrNull(1)?.trim().takeUnless { it.isNullOrBlank() } ?: raw.trim()
            if (ch.isNotBlank()) topicPool += subj to "Weak Topic: $ch"
        }
        safeSubjects.forEach { subj ->
            val chapters = defaultTopicsBySubject[subj]
                ?: listOf("$subj Core Concepts", "$subj Important Formulas", "$subj PYQ Practice", "$subj Mock Revision")
            chapters.forEach { ch -> topicPool += subj to ch }
        }

        val items = mutableListOf<StudyPlanItem>()
        val cal = Calendar.getInstance()
        val totalDaysToPlan = daysLeft.coerceIn(3, 14)

        var topicIndex = 0
        for (day in 1..totalDaysToPlan) {
            val dateLabel = displayFmt.format(cal.time)
            for (slot in 1..sessionsPerDay) {
                val (subj, topic) = if (topicIndex < topicPool.size) {
                    topicPool[topicIndex++]
                } else {
                    val s = safeSubjects[(day + slot) % safeSubjects.size]
                    s to "PYQ & Weak-Topic Revision ($s)"
                }
                val priority = when {
                    day <= 3 -> "HIGH"
                    day <= 7 -> "MEDIUM"
                    else -> "REVISION"
                }
                items += StudyPlanItem(
                    id = "plan_${day}_${slot}_${UUID.randomUUID().toString().take(6)}",
                    dayNumber = day,
                    dateLabel = dateLabel,
                    subject = subj,
                    topic = topic,
                    durationHours = String.format(Locale.US, "%.1f", hoursPerSession).toDouble(),
                    completed = false,
                    priority = priority
                )
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        return StudyPlanUi(
            gradeClass = gradeClass,
            subjects = safeSubjects,
            examDateKey = examDateKey,
            daysRemaining = daysLeft,
            dailyHours = dailyHours,
            items = items,
            generatedByAi = false
        )
    }

    /**
     * Automatically redistributes all pending (uncompleted) topics evenly across upcoming days
     * starting from today until the target exam date.
     */
    fun autoAdjustSchedule(current: StudyPlanUi): StudyPlanUi {
        val completed = current.items.filter { it.completed }
        val pending = current.items.filterNot { it.completed }
        if (pending.isEmpty()) return current

        val daysLeft = calculateDaysRemaining(current.examDateKey)
        val sessionsPerDay = max(1, (current.dailyHours / 1.5).toInt().coerceIn(1, 4))
        val cal = Calendar.getInstance()

        val redistributed = pending.mapIndexed { idx, item ->
            val dayOffset = idx / sessionsPerDay
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val dayNumber = (dayOffset + 1).coerceAtMost(daysLeft)
            val priority = if (dayNumber <= 2) "URGENT" else item.priority
            item.copy(
                dayNumber = dayNumber,
                dateLabel = displayFmt.format(dayCal.time),
                priority = priority
            )
        }
        return current.copy(
            daysRemaining = daysLeft,
            items = completed + redistributed
        )
    }

    fun serializeItems(items: List<StudyPlanItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dayNumber", item.dayNumber)
                    put("dateLabel", item.dateLabel)
                    put("subject", item.subject)
                    put("topic", item.topic)
                    put("durationHours", item.durationHours)
                    put("completed", item.completed)
                    put("priority", item.priority)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeItems(raw: String): List<StudyPlanItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                StudyPlanItem(
                    id = obj.optString("id", "item_$i"),
                    dayNumber = obj.optInt("dayNumber", 1),
                    dateLabel = obj.optString("dateLabel", "Day ${i + 1}"),
                    subject = obj.optString("subject", "General"),
                    topic = obj.optString("topic", "Revision"),
                    durationHours = obj.optDouble("durationHours", 1.0),
                    completed = obj.optBoolean("completed", false),
                    priority = obj.optString("priority", "HIGH")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
