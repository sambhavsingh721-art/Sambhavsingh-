package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- 1. Career Navigator ---
enum class CareerStream(val label: String, val shortLabel: String) {
    SCIENCE_PCM("Science (PCM)", "PCM"),
    SCIENCE_PCB("Science (PCB)", "PCB"),
    COMMERCE("Commerce", "Commerce"),
    ARTS("Arts & Humanities", "Arts")
}

data class CareerOption(
    val id: String,
    val title: String,
    val stream: CareerStream,
    val summary: String,
    val requiredQualification: String,
    val degreeCourses: List<String>,
    val entranceExams: List<String>,
    val topColleges: List<String>,
    val roadmapSteps: List<String>,
    val salaryRangeHint: String
)

data class CareerQuizQuestion(
    val id: String,
    val question: String,
    val options: List<Pair<String, CareerStream>>
)

@Keep
@IgnoreExtraProperties
data class FirestoreCareerProfile(
    val userId: String = "",
    val recommendedStream: String = CareerStream.SCIENCE_PCM.name,
    val pcmScore: Int = 0,
    val pcbScore: Int = 0,
    val commerceScore: Int = 0,
    val artsScore: Int = 0,
    val savedCareerIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- 2. Smart Rank Predictor ---
data class RankPredictionReport(
    val hasEnoughData: Boolean,
    val estimatedScoreLow: Int,
    val estimatedScoreHigh: Int,
    val averageScore: Int,
    val improvementPercent: Int,
    val estimatedBandLabel: String,
    val estimatedPercentileRange: String,
    val strongestSubject: String,
    val weakestSubject: String,
    val suggestions: List<String>,
    val disclaimer: String = "Estimated performance range based on your mock tests only — NOT a guaranteed or official board/exam rank."
)

// --- 3. Focus Room ---
enum class FocusPreset(val label: String, val minutes: Int, val isBreak: Boolean = false) {
    POMODORO("Pomodoro 25m", 25, false),
    DEEP_WORK("Deep Focus 50m", 50, false),
    SHORT_BREAK("Short Break 5m", 5, true),
    LONG_BREAK("Long Break 15m", 15, true)
}

@Keep
@IgnoreExtraProperties
data class FirestoreFocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Focused Study",
    val subject: String = "General",
    val durationMinutes: Int = 25,
    val sessionType: String = "POMODORO",
    val dateKey: String = "",
    val dayLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FocusDayStat(
    val dayLabel: String,
    val minutes: Int
)

// --- 4. National Leaderboard ---
enum class LeaderboardPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Keep
@IgnoreExtraProperties
data class FirestoreLeaderboardProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val gradeLabel: String = "Class 10 • CBSE",
    val xpPoints: Int = 0,
    val weeklyXp: Int = 0,
    val monthlyXp: Int = 0,
    val quizBestPercent: Int = 0,
    val streakDays: Int = 0,
    val badgeCount: Int = 0,
    val hidePublicProfile: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- 5. AI Study Planner ---
data class StudyPlanItem(
    val id: String = "",
    val dayNumber: Int = 1,
    val dateLabel: String = "",
    val subject: String = "",
    val topic: String = "",
    val durationHours: Double = 1.0,
    val completed: Boolean = false,
    val priority: String = "HIGH"
)

data class StudyPlanUi(
    val gradeClass: Int = 10,
    val subjects: List<String> = listOf("Mathematics", "Physics", "Chemistry"),
    val examDateKey: String = "",
    val daysRemaining: Int = 30,
    val dailyHours: Double = 3.0,
    val items: List<StudyPlanItem> = emptyList(),
    val generatedByAi: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class FirestoreStudyPlan(
    val userId: String = "",
    val gradeClass: Int = 10,
    val subjects: List<String> = emptyList(),
    val examDateKey: String = "",
    val dailyHours: Double = 3.0,
    val generatedByAi: Boolean = false,
    val itemsSerialized: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- 6. Doubt Discussion Replies ---
@Keep
@IgnoreExtraProperties
data class FirestoreCommunityReply(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorRole: String = "STUDENT",
    val body: String = "",
    val resourceUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)
