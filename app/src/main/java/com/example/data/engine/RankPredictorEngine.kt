package com.example.data.engine

import com.example.data.model.ChapterAccuracy
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.RankPredictionReport
import com.example.data.model.SubjectPerformance
import kotlin.math.roundToInt

/**
 * Pure deterministic analytics engine for Smart Rank Predictor.
 * Always produces estimated performance bands only — never claims official exam ranks.
 */
object RankPredictorEngine {

    fun analyze(
        attempts: List<ExamAttemptEntity>,
        subjectPerformance: List<SubjectPerformance>,
        chapterAccuracies: List<ChapterAccuracy>
    ): RankPredictionReport {
        val activeSubjects = subjectPerformance.filter { it.attempted > 0 }
        val activeChapters = chapterAccuracies.filter { it.attempts > 0 }

        if (attempts.isEmpty() && activeSubjects.isEmpty()) {
            return RankPredictionReport(
                hasEnoughData = false,
                estimatedScoreLow = 0,
                estimatedScoreHigh = 0,
                averageScore = 0,
                improvementPercent = 0,
                estimatedBandLabel = "Complete 1 mock test to unlock estimate",
                estimatedPercentileRange = "N/A",
                strongestSubject = "Not measured yet",
                weakestSubject = "Not measured yet",
                suggestions = listOf(
                    "Take your first timed mock test in Smart Exam Simulator to generate an estimated score band.",
                    "Practice at least 10 questions across Mathematics and Science so chapter gaps can be identified."
                )
            )
        }

        val sortedChrono = attempts.sortedBy { it.timestamp }
        val avgScore = when {
            sortedChrono.isNotEmpty() -> sortedChrono.map { it.scorePercent }.average().roundToInt().coerceIn(0, 100)
            else -> activeSubjects.map { it.accuracy }.average().roundToInt().coerceIn(0, 100)
        }

        val improvement = if (sortedChrono.size >= 2) {
            val first = sortedChrono.first().scorePercent
            val latest = sortedChrono.last().scorePercent
            (latest - first).coerceIn(-100, 100)
        } else {
            0
        }

        // Confidence spread narrows slightly with more completed mock tests
        val spread = when {
            sortedChrono.size >= 5 -> 4
            sortedChrono.size >= 3 -> 6
            else -> 9
        }
        val trendBonus = if (improvement > 5) 2 else if (improvement < -5) -2 else 0
        val low = (avgScore - spread + trendBonus).coerceIn(0, 100)
        val high = (avgScore + spread + trendBonus).coerceIn(low, 100)

        val (bandLabel, percentileRange) = when {
            avgScore >= 90 -> "Top Readiness Band (Merit Zone)" to "Est. 90th–98th percentile"
            avgScore >= 80 -> "Strong Readiness Band (Distinction)" to "Est. 75th–90th percentile"
            avgScore >= 65 -> "Solid Progress Band (First Division)" to "Est. 55th–75th percentile"
            avgScore >= 50 -> "Developing Band (Focus Needed)" to "Est. 35th–55th percentile"
            else -> "Foundation Building Band" to "Est. 15th–35th percentile"
        }

        val strongest = activeSubjects.maxByOrNull { it.accuracy }?.subject
            ?: sortedChrono.maxByOrNull { it.scorePercent }?.subject
            ?: "N/A"
        val weakest = activeSubjects.minByOrNull { it.accuracy }?.subject
            ?: sortedChrono.minByOrNull { it.scorePercent }?.subject
            ?: "N/A"

        val weakChapters = activeChapters.filter { it.accuracy < 70 }.sortedBy { it.accuracy }.take(2)
        val suggestions = buildList {
            if (weakChapters.isNotEmpty()) {
                weakChapters.forEach { ch ->
                    add("Prioritize ${ch.chapter} (${ch.subject} • ${ch.accuracy}% accuracy): revise formulas and retry wrong questions in Smart Revision.")
                }
            } else if (weakest != "N/A" && weakest != strongest) {
                add("Dedicate 30 extra minutes daily to $weakest to balance your scores alongside $strongest.")
            }
            if (improvement > 0) {
                add("Nice momentum (+$improvement% improvement across mock tests). Maintain 1 timed mock test per week.")
            } else if (improvement < 0) {
                add("Recent scores dipped by ${-improvement}%. Run a 25-minute Focus Room review of your most recent mistakes before the next mock.")
            }
            if (avgScore < 85) {
                add("Attempt Assertion-Reason and Case-Based PYQs to lift your estimated score ceiling by 5–8%.")
            } else {
                add("Practice full 3-hour board pattern papers under timed conditions to lock in speed and step-marking precision.")
            }
        }

        return RankPredictionReport(
            hasEnoughData = true,
            estimatedScoreLow = low,
            estimatedScoreHigh = high,
            averageScore = avgScore,
            improvementPercent = improvement,
            estimatedBandLabel = bandLabel,
            estimatedPercentileRange = percentileRange,
            strongestSubject = strongest,
            weakestSubject = weakest,
            suggestions = suggestions
        )
    }
}
