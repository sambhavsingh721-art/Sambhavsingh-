package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    STUDENT("Student"),
    TEACHER("Teacher"),
    ADMIN("Admin")
}

enum class QuestionType(val label: String, val shortLabel: String) {
    MCQ("Multiple Choice (MCQ)", "MCQ"),
    MSQ("Multiple Select (MSQ)", "MSQ"),
    TRUE_FALSE("True / False", "T/F"),
    FILL_BLANK("Fill in the Blanks", "Blank"),
    VERY_SHORT("Very Short Answer", "VSA"),
    SHORT("Short Answer", "SA"),
    LONG("Long Answer", "LA"),
    CASE_BASED("Case-Based", "Case"),
    ASSERTION_REASON("Assertion & Reason", "A&R"),
    COMPETENCY("Competency-Based", "Comp")
}

enum class DifficultyLevel(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

enum class NoteCategory(val label: String) {
    SHORT("Short Notes"),
    DETAILED("Detailed Notes"),
    NCERT("NCERT Solutions"),
    FORMULA("Formula Sheet"),
    MINDMAP("Mind Map"),
    DEFINITION("Definitions"),
    REVISION("Revision PDF"),
    HANDWRITTEN("Handwritten Style")
}

// --- Firestore DTOs (1:1 parity with firestore.rules, no `is`-prefixed Booleans) ---

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val gradeClass: Int = 10,
    val board: String = "CBSE",
    val subjects: List<String> = emptyList(),
    val dailyGoalMinutes: Int = 120,
    val studiedMinutesToday: Int = 0,
    val totalStudyHours: Double = 0.0,
    val streakDays: Int = 1,
    val completedChapters: Int = 0,
    val totalChapters: Int = 45,
    val xpPoints: Int = 0,
    val weeklyChallengeDone: Int = 0,
    val weeklyChallengeTarget: Int = 5,
    val weeklyRewardClaimed: Boolean = false,
    val hidePublicProfile: Boolean = false,
    val role: String = UserRole.STUDENT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreQuestion(
    @DocumentId val id: String = "",
    val prompt: String = "",
    val questionType: String = QuestionType.MCQ.name,
    val subject: String = "Mathematics",
    val chapter: String = "",
    val gradeClass: Int = 10,
    val board: String = "CBSE",
    val difficulty: String = DifficultyLevel.MEDIUM.name,
    val optionsCsv: String = "",
    val correctAnswer: String = "",
    val explanation: String = "",
    val hint: String = "",
    val marks: Int = 1,
    val yearTag: String = "",
    val pyq: Boolean = false,
    val repeated: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStudyMaterial(
    @DocumentId val id: String = "",
    val materialKind: String = "NOTE", // PAPER or NOTE
    val title: String = "",
    val subject: String = "Science",
    val chapter: String = "",
    val gradeClass: Int = 10,
    val board: String = "CBSE",
    val year: Int = 2025,
    val durationMinutes: Int = 180,
    val totalMarks: Int = 80,
    val patternLabel: String = "",
    val markingScheme: String = "",
    val answerKeySummary: String = "",
    val pyqPaper: Boolean = false,
    val noteType: String = NoteCategory.SHORT.name,
    val summary: String = "",
    val contentBody: String = "",
    val storageUrl: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreVideoLecture(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val chapter: String = "",
    val gradeClass: Int = 10,
    val durationLabel: String = "10:00",
    val shortRevision: Boolean = false,
    val teacherName: String = "",
    val keyTakeaways: String = "",
    val videoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreLiveClass(
    @DocumentId val id: String = "",
    val title: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val chapter: String = "",
    val gradeClass: Int = 10,
    val scheduleTime: String = "",
    val status: String = "UPCOMING",
    val attendees: Int = 0,
    val notesSummary: String = "",
    val meetingLink: String? = null,
    val recordingLink: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreClassMessage(
    @DocumentId val id: String = "",
    val classId: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderRole: String = "STUDENT",
    val message: String = "",
    val doubt: Boolean = false,
    val answered: Boolean = false,
    val answerText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTestResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val paperTitle: String = "",
    val subject: String = "",
    val totalQuestions: Int = 0,
    val attempted: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
    val markedForReview: Int = 0,
    val scorePercent: Int = 0,
    val timeTakenSeconds: Int = 0,
    val mode: String = "Smart Timer",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreManagedUser(
    @DocumentId val id: String = "",
    val name: String = "",
    val role: String = "STUDENT",
    val gradeOrDept: String = "",
    val board: String = "CBSE",
    val accuracyPercent: Int = 0,
    val xpPoints: Int = 0,
    val status: String = "Active",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAttempt(
    val userId: String = "",
    val questionId: String = "",
    val attemptedCount: Int = 0,
    val correctCount: Int = 0,
    val lastWrong: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreVideoProgress(
    val userId: String = "",
    val lectureId: String = "",
    val progressPercent: Int = 0,
    val notesDownloaded: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreNotePref(
    val userId: String = "",
    val noteId: String = "",
    val bookmarked: Boolean = false,
    val downloaded: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreClassState(
    val userId: String = "",
    val classId: String = "",
    val attended: Boolean = false,
    val reminderSet: Boolean = false,
    val notesDownloaded: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- UI Projection Models (preserving existing screen APIs without UI redesign) ---

data class StudentProfileEntity(
    val id: Int = 1,
    val userId: String = "",
    val name: String = "Student",
    val email: String = "",
    val photoUrl: String? = null,
    val gradeClass: Int = 10,
    val board: String = "CBSE",
    val dailyGoalMinutes: Int = 120,
    val studiedMinutesToday: Int = 0,
    val totalStudyHours: Float = 0f,
    val streakDays: Int = 1,
    val completedChapters: Int = 0,
    val totalChapters: Int = 45,
    val xpPoints: Int = 0,
    val weeklyChallengeDone: Int = 0,
    val weeklyChallengeTarget: Int = 5,
    val roleName: String = UserRole.STUDENT.name,
    val isLoggedIn: Boolean = true,
    val hidePublicProfile: Boolean = false
)

data class QuestionEntity(
    val id: Int = 0,
    val docId: String = "",
    val prompt: String,
    val questionType: String,
    val subject: String,
    val chapter: String,
    val gradeClass: Int,
    val board: String,
    val difficulty: String,
    val optionsCsv: String = "",
    val correctAnswer: String,
    val explanation: String,
    val hint: String,
    val marks: Int = 1,
    val yearTag: String = "",
    val isPyq: Boolean = false,
    val isRepeated: Boolean = false,
    val isBookmarked: Boolean = false,
    val attemptedCount: Int = 0,
    val correctCount: Int = 0,
    val lastWrong: Boolean = false
)

data class SamplePaperEntity(
    val id: Int = 0,
    val docId: String = "",
    val title: String,
    val board: String,
    val gradeClass: Int,
    val subject: String,
    val year: Int,
    val durationMinutes: Int,
    val totalMarks: Int,
    val patternLabel: String,
    val markingScheme: String,
    val answerKeySummary: String,
    val isDownloaded: Boolean = false,
    val isPyqPaper: Boolean = false,
    val storageUrl: String? = null
)

data class ExamAttemptEntity(
    val id: Int = 0,
    val docId: String = "",
    val paperTitle: String,
    val subject: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val wrong: Int,
    val markedForReview: Int,
    val scorePercent: Int,
    val timeTakenSeconds: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val mode: String = "Mock Test"
)

data class LiveClassEntity(
    val id: Int = 0,
    val docId: String = "",
    val title: String,
    val teacherName: String,
    val subject: String,
    val chapter: String,
    val gradeClass: Int,
    val scheduleTime: String,
    val status: String,
    val attendees: Int,
    val notesSummary: String,
    val meetingLink: String? = null,
    val recordingLink: String? = null,
    val isAttended: Boolean = false,
    val isReminderSet: Boolean = false,
    val isNotesDownloaded: Boolean = false
)

data class ClassChatMessageEntity(
    val id: Int = 0,
    val docId: String = "",
    val classId: Int = 0,
    val classDocId: String = "",
    val senderName: String,
    val senderRole: String,
    val message: String,
    val isDoubt: Boolean = false,
    val isAnswered: Boolean = false,
    val answerText: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class VideoLectureEntity(
    val id: Int = 0,
    val docId: String = "",
    val title: String,
    val subject: String,
    val chapter: String,
    val gradeClass: Int,
    val durationLabel: String,
    val isShortRevision: Boolean,
    val teacherName: String,
    val progressPercent: Int,
    val keyTakeaways: String,
    val videoUrl: String? = null,
    val isNotesDownloaded: Boolean = false
)

data class StudyNoteEntity(
    val id: Int = 0,
    val docId: String = "",
    val title: String,
    val subject: String,
    val chapter: String,
    val gradeClass: Int,
    val noteType: String,
    val summary: String,
    val contentBody: String,
    val storageUrl: String? = null,
    val isBookmarked: Boolean = false,
    val isDownloaded: Boolean = false
)

data class ManagedUserEntity(
    val id: Int = 0,
    val docId: String = "",
    val name: String,
    val role: String,
    val gradeOrDept: String,
    val board: String,
    val accuracyPercent: Int,
    val xpPoints: Int,
    val status: String = "Active"
)

data class ScheduleItem(
    val time: String,
    val title: String,
    val subject: String,
    val duration: String,
    val isCompleted: Boolean
)

data class PollOption(
    val id: String,
    val label: String,
    val votes: Int
)

data class LivePollState(
    val question: String,
    val options: List<PollOption>,
    val selectedOptionId: String? = null
)

data class AchievementBadge(
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val iconKey: String
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val gradeLabel: String,
    val xpPoints: Int,
    val streakDays: Int,
    val isCurrentUser: Boolean = false
)

data class AiMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val language: String = "English",
    val imageUri: String? = null,
    val isPlaceholderResponse: Boolean = false,
    val isError: Boolean = false,
    val followUpPrompts: List<String> = emptyList()
)

data class SubjectPerformance(
    val subject: String,
    val accuracy: Int,
    val attempted: Int,
    val correct: Int
)

data class ChapterAccuracy(
    val chapter: String,
    val subject: String,
    val accuracy: Int,
    val attempts: Int
)

enum class AppTab(val label: String) {
    HOME("Home"),
    PRACTICE("Practice"),
    CLASSES("Classes"),
    AI_TUTOR("EduAsk"),
    MORE("More")
}

sealed interface AppDestination {
    data object Root : AppDestination
    data object PyqHub : AppDestination
    data object SamplePapers : AppDestination
    data class ExamSimulator(
        val title: String = "Smart Full Mock Test",
        val subjectFilter: String = "All",
        val durationMinutes: Int = 60,
        val questionIds: List<Int> = emptyList()
    ) : AppDestination
    data object VideoLectures : AppDestination
    data object NotesLibrary : AppDestination
    data object Analytics : AppDestination
    data object Gamification : AppDestination
    data object AdminTeacherPanel : AppDestination
    data object AboutFounders : AppDestination
    data object Community : AppDestination
    data object DailyQuiz : AppDestination
    data object SmartRevision : AppDestination
    data object CareerNavigator : AppDestination
    data object RankPredictor : AppDestination
    data object FocusRoom : AppDestination
    data object NationalLeaderboard : AppDestination
    data object StudyPlanner : AppDestination
}
