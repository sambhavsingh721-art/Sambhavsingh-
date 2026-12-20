package com.example

import com.example.data.db.SeedData
import com.example.data.engine.RankPredictorEngine
import com.example.data.engine.StudyPlannerEngine
import com.example.data.model.CareerCatalogData
import com.example.data.model.CareerStream
import com.example.data.model.ChapterAccuracy
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.FirestoreFocusSession
import com.example.data.model.FocusPreset
import com.example.data.model.NoteCategory
import com.example.data.model.SubjectPerformance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdvancedFeaturesTest {

    @Test
    fun rankPredictor_returnsHonestEmptyStateWithoutData() {
        val report = RankPredictorEngine.analyze(
            attempts = emptyList(),
            subjectPerformance = emptyList(),
            chapterAccuracies = emptyList()
        )
        assertFalse(report.hasEnoughData)
        assertEquals(0, report.estimatedScoreLow)
        assertEquals(0, report.estimatedScoreHigh)
        assertEquals("N/A", report.estimatedPercentileRange)
        assertTrue(report.suggestions.isNotEmpty())
    }

    @Test
    fun rankPredictor_computesEstimatedRangeImprovementAndSubjects() {
        val attempts = listOf(
            ExamAttemptEntity(
                paperTitle = "Mock 1",
                subject = "Mathematics",
                totalQuestions = 10,
                attempted = 10,
                correct = 6,
                wrong = 4,
                markedForReview = 0,
                scorePercent = 60,
                timeTakenSeconds = 900,
                timestamp = 1_000L,
                mode = "Smart Timer"
            ),
            ExamAttemptEntity(
                paperTitle = "Mock 2",
                subject = "Physics",
                totalQuestions = 10,
                attempted = 10,
                correct = 8,
                wrong = 2,
                markedForReview = 1,
                scorePercent = 80,
                timeTakenSeconds = 850,
                timestamp = 2_000L,
                mode = "Smart Timer"
            )
        )
        val subjects = listOf(
            SubjectPerformance("Mathematics", 62, 10, 6),
            SubjectPerformance("Physics", 88, 10, 9)
        )
        val chapters = listOf(
            ChapterAccuracy("Quadratic Equations", "Mathematics", 50, 4),
            ChapterAccuracy("Optics", "Physics", 90, 5)
        )

        val report = RankPredictorEngine.analyze(attempts, subjects, chapters)

        assertTrue(report.hasEnoughData)
        assertEquals(70, report.averageScore)
        assertEquals(20, report.improvementPercent)
        assertTrue(report.estimatedScoreLow <= report.estimatedScoreHigh)
        assertTrue(report.estimatedPercentileRange.startsWith("Est."))
        assertEquals("Physics", report.strongestSubject)
        assertEquals("Mathematics", report.weakestSubject)
        assertTrue(report.suggestions.any { it.contains("Quadratic Equations") })
    }

    @Test
    fun studyPlanner_generatesPrioritizesWeakTopicsAndAutoAdjusts() {
        val examDate = StudyPlannerEngine.defaultExamDateKey(daysAhead = 10)
        assertTrue(StudyPlannerEngine.calculateDaysRemaining(examDate) in 9..11)

        val plan = StudyPlannerEngine.generateLocalSchedule(
            gradeClass = 10,
            subjects = listOf("Mathematics", "Physics"),
            examDateKey = examDate,
            dailyHours = 3.0,
            weakTopics = listOf("Mathematics: Trigonometry")
        )

        assertTrue(plan.items.isNotEmpty())
        assertTrue(plan.items.first().topic.contains("Trigonometry"))

        // Mark first item done, then auto-adjust pending ones
        val marked = plan.copy(
            items = plan.items.mapIndexed { idx, item ->
                if (idx == 0) item.copy(completed = true) else item
            }
        )
        val adjusted = StudyPlannerEngine.autoAdjustSchedule(marked)
        assertEquals(1, adjusted.items.count { it.completed })
        assertEquals(plan.items.size, adjusted.items.size)

        // JSON serialize / deserialize roundtrip
        val encoded = StudyPlannerEngine.serializeItems(adjusted.items)
        val decoded = StudyPlannerEngine.deserializeItems(encoded)
        assertEquals(adjusted.items.size, decoded.size)
        assertEquals(adjusted.items.first().topic, decoded.first().topic)
        assertTrue(decoded.first().completed)
    }

    @Test
    fun careerCatalog_evaluatesStreamQuizAndProvidesRoadmaps() {
        assertTrue(CareerCatalogData.options.size >= 8)
        CareerCatalogData.options.forEach { option ->
            assertTrue(option.roadmapSteps.isNotEmpty())
            assertTrue(option.entranceExams.isNotEmpty())
            assertTrue(option.topColleges.isNotEmpty())
        }
        CareerStream.entries.forEach { stream ->
            assertNotNull(CareerCatalogData.streamGuides[stream])
        }

        val answers = mapOf(
            "q1" to CareerStream.SCIENCE_PCM,
            "q2" to CareerStream.SCIENCE_PCM,
            "q3" to CareerStream.SCIENCE_PCM,
            "q4" to CareerStream.COMMERCE,
            "q5" to CareerStream.ARTS
        )
        val profile = CareerCatalogData.evaluateQuiz(answers)
        assertEquals(CareerStream.SCIENCE_PCM.name, profile.recommendedStream)
        assertEquals(60, profile.pcmScore)
        assertEquals(20, profile.commerceScore)
        assertEquals(20, profile.artsScore)
        assertEquals(0, profile.pcbScore)
    }

    @Test
    fun focusPresetsAndDigitalLibraryFilters_areValid() {
        assertEquals(25, FocusPreset.POMODORO.minutes)
        assertEquals(50, FocusPreset.DEEP_WORK.minutes)
        assertEquals(5, FocusPreset.SHORT_BREAK.minutes)
        assertEquals(15, FocusPreset.LONG_BREAK.minutes)

        val sessions = listOf(
            FirestoreFocusSession(durationMinutes = 25, sessionType = "POMODORO"),
            FirestoreFocusSession(durationMinutes = 5, sessionType = "SHORT_BREAK"),
            FirestoreFocusSession(durationMinutes = 50, sessionType = "DEEP_WORK")
        )
        val focusTotal = sessions.filterNot { it.sessionType.endsWith("BREAK") }.sumOf { it.durationMinutes }
        assertEquals(75, focusTotal)

        assertTrue(SeedData.studyNotes.any { it.noteType == NoteCategory.NCERT.name })
        assertTrue(SeedData.studyNotes.any { it.noteType == NoteCategory.REVISION.name })
    }
}
