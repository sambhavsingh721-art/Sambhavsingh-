package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import android.app.Application
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.db.SeedData
import com.example.data.engine.StudyPlannerEngine
import com.example.data.model.AchievementBadge
import com.example.data.model.AiMessage
import com.example.data.model.AppDestination
import com.example.data.model.AppTab
import com.example.data.model.ChapterAccuracy
import com.example.data.model.ClassChatMessageEntity
import com.example.data.model.DefaultFounders
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.FirestoreAnnouncement
import com.example.data.model.FirestoreCareerProfile
import com.example.data.model.FirestoreCommunityPost
import com.example.data.model.FirestoreCommunityReply
import com.example.data.model.FirestoreFocusSession
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LivePollState
import com.example.data.model.PollOption
import com.example.data.model.QuestionEntity
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudyPlanUi
import com.example.data.model.SubjectPerformance
import com.example.data.model.UserRole
import com.example.ui.components.EduGradientBackground
import com.example.ui.screens.AboutAndFoundersScreen
import com.example.ui.screens.AdminTeacherPanelScreen
import com.example.ui.screens.AnalyticsAndGamificationScreen
import com.example.ui.screens.EduAskScreen
import com.example.ui.screens.CareerNavigatorScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DailyQuizScreen
import com.example.ui.screens.FocusRoomScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LiveClassroomScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NationalLeaderboardScreen
import com.example.ui.screens.PyqAndPapersScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.RankPredictorScreen
import com.example.ui.screens.SmartExamScreen
import com.example.ui.screens.SmartRevisionScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.screens.VideoAndNotesScreen
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EduLiftTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.viewmodel.ActiveExamState
import com.example.ui.viewmodel.EduAskViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PREVIEW_RELEASE_UPDATES = listOf(
    "New Feature" to "Founder Corner (Meet Our Founders) with @thakur_sambhav_singh & @thakursuraj_5, official Instagram links, and editable Admin settings.",
    "New Feature" to "Student Community forum with chapter-wise filtering, doubts, study tips, achievements, and moderation reporting.",
    "New Feature" to "Daily Quiz Challenge (10 questions daily, countdown timer, explanations & XP/streak).",
    "New Feature" to "Smart Revision Mode covering weak chapters, mistakes, bookmarks, formulas, definitions, and quick revision tests.",
    "Update" to "Achievements & downloadable PDF certificates for real unlocked milestones (zero fake stats).",
    "Update" to "Pre-publish Preview Mode active — explore every screen instantly. Google Sign-In stays ready for cloud sync & publishing."
)

/**
 * Local-only pre-publish Preview Mode shell.
 * Keeps zero unauthenticated Firestore reads/writes and preserves all zero-trust security rules.
 * Once the user signs in with Google, EduLiftApp switches automatically to live Cloud Firestore.
 */
@Composable
fun EduLiftPreviewContent(
    onRequestSignIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val previewEduAskFactory = remember(app) {
        viewModelFactory {
            initializer {
                EduAskViewModel(app, null)
            }
        }
    }
    val previewEduAskVm: EduAskViewModel = viewModel(key = "eduask_preview_local", factory = previewEduAskFactory)
    val snackbarHostState = remember { SnackbarHostState() }
    val todayDateKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var isDarkMode by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var backStack by remember { mutableStateOf<List<AppDestination>>(listOf(AppDestination.Root)) }
    val destination = backStack.lastOrNull() ?: AppDestination.Root

    // Zero fake stats or achievements — all progress starts clean in preview
    var profile by remember {
        mutableStateOf(
            StudentProfileEntity(
                id = 1,
                userId = "preview_local",
                name = "Preview Student",
                email = "Not signed in • Local preview",
                gradeClass = 10,
                board = "CBSE",
                dailyGoalMinutes = 120,
                studiedMinutesToday = 0,
                totalStudyHours = 0f,
                streakDays = 0,
                completedChapters = 0,
                totalChapters = 45,
                xpPoints = 0,
                weeklyChallengeDone = 0,
                weeklyChallengeTarget = 5,
                roleName = UserRole.STUDENT.name,
                isLoggedIn = false
            )
        )
    }

    var questions by remember {
        mutableStateOf(
            SeedData.questions.mapIndexed { idx, q ->
                q.copy(
                    id = idx + 1,
                    docId = "preview_q_$idx",
                    isBookmarked = false,
                    attemptedCount = 0,
                    correctCount = 0,
                    lastWrong = false
                )
            }
        )
    }
    var papers by remember {
        mutableStateOf(
            SeedData.samplePapers.mapIndexed { idx, p ->
                p.copy(id = idx + 1, docId = "preview_p_$idx", isDownloaded = false)
            }
        )
    }
    var notes by remember {
        mutableStateOf(
            SeedData.studyNotes.mapIndexed { idx, n ->
                n.copy(id = idx + 1, docId = "preview_n_$idx", isBookmarked = false, isDownloaded = false)
            }
        )
    }
    var lectures by remember {
        mutableStateOf(
            SeedData.videoLectures.mapIndexed { idx, v ->
                v.copy(id = idx + 1, docId = "preview_v_$idx", progressPercent = 0, isNotesDownloaded = false)
            }
        )
    }
    var liveClasses by remember {
        mutableStateOf(
            SeedData.liveClasses.mapIndexed { idx, c ->
                c.copy(id = idx + 1, docId = "preview_c_$idx", isAttended = false, isReminderSet = false, isNotesDownloaded = false)
            }
        )
    }
    var scheduleItems by remember { mutableStateOf(SeedData.todaySchedule.map { it.copy(isCompleted = false) }) }
    var examAttempts by remember { mutableStateOf<List<ExamAttemptEntity>>(emptyList()) }
    var chatMessages by remember { mutableStateOf<List<ClassChatMessageEntity>>(emptyList()) }
    var communityPosts by remember { mutableStateOf<List<FirestoreCommunityPost>>(emptyList()) }
    var founders by remember { mutableStateOf(DefaultFounders.list) }
    var announcements by remember { mutableStateOf<List<FirestoreAnnouncement>>(emptyList()) }
    var dailyQuizBestPercent by remember { mutableStateOf(0) }
    var livePoll by remember {
        mutableStateOf(
            LivePollState(
                question = "For a concave mirror, where must an object be placed to get a virtual, erect & magnified image?",
                options = listOf(
                    PollOption("a", "At Infinity", 0),
                    PollOption("b", "Between F and P (Pole)", 0),
                    PollOption("c", "At Centre of Curvature C", 0),
                    PollOption("d", "Beyond C", 0)
                )
            )
        )
    }
    var isScreenSharing by remember { mutableStateOf(true) }
    var handRaised by remember { mutableStateOf(false) }
    var aiLanguage by remember { mutableStateOf("English") }
    var aiMessages by remember {
        mutableStateOf(
            listOf(
                AiMessage(
                    isUser = false,
                    text = "Preview Mode is active. Sign in with Google when ready to enable live Gemini AI step-by-step solutions and image doubt solving.",
                    isPlaceholderResponse = false,
                    followUpPrompts = listOf(
                        "Explain Ohm's law in simple words",
                        "Give a worked example of quadratics"
                    )
                )
            )
        )
    }
    var activeExam by remember { mutableStateOf(ActiveExamState()) }
    var focusSessions by remember { mutableStateOf<List<FirestoreFocusSession>>(emptyList()) }
    var studyPlan by remember { mutableStateOf<StudyPlanUi?>(null) }
    var careerProfile by remember { mutableStateOf<FirestoreCareerProfile?>(null) }
    var selectedLeaderboardPeriod by remember { mutableStateOf(LeaderboardPeriod.DAILY) }
    var repliesByPost by remember { mutableStateOf<Map<String, List<FirestoreCommunityReply>>>(emptyMap()) }

    fun toast(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun awardPreviewXp(xp: Int, minutes: Int = 5) {
        profile = profile.copy(
            xpPoints = profile.xpPoints + xp,
            studiedMinutesToday = profile.studiedMinutesToday + minutes,
            totalStudyHours = profile.totalStudyHours + (minutes / 60f)
        )
    }

    fun submitPreviewExam(autoSubmitted: Boolean) {
        val state = activeExam
        if (state.isSubmitted || state.questions.isEmpty()) return
        var correct = 0
        var wrong = 0
        state.questions.forEach { q ->
            val picked = state.selectedAnswers[q.id]
            if (!picked.isNullOrBlank()) {
                val isMatch = picked.trim().equals(q.correctAnswer.trim(), ignoreCase = true) ||
                    (q.correctAnswer.contains("|") && picked.split("|").toSet() == q.correctAnswer.split("|").toSet()) ||
                    (q.optionsCsv.isBlank() && picked.length >= 6)
                if (isMatch) correct++ else wrong++
            }
        }
        val scorePercent = ((correct.toFloat() / state.questions.size) * 100).toInt()
        val timeTaken = (state.durationMinutes * 60 - state.remainingSeconds).coerceAtLeast(1)
        val attempt = ExamAttemptEntity(
            paperTitle = state.title,
            subject = state.subject,
            totalQuestions = state.questions.size,
            attempted = state.selectedAnswers.size,
            correct = correct,
            wrong = wrong,
            markedForReview = state.markedForReview.size,
            scorePercent = scorePercent,
            timeTakenSeconds = timeTaken,
            mode = if (autoSubmitted) "Auto-Submitted (Preview)" else "Preview Timer"
        )
        examAttempts = listOf(attempt) + examAttempts
        activeExam = state.copy(isActive = false, isSubmitted = true, lastResult = attempt)
        awardPreviewXp(50 + correct * 10, (timeTaken / 60).coerceAtLeast(5))
        toast("Exam finished! Scored $scorePercent% (saved locally in preview)")
    }

    LaunchedEffect(activeExam.isActive, activeExam.isSubmitted) {
        while (activeExam.isActive && !activeExam.isSubmitted) {
            delay(1000L)
            val current = activeExam
            if (current.remainingSeconds <= 1) {
                activeExam = current.copy(remainingSeconds = 0)
                submitPreviewExam(autoSubmitted = true)
                break
            } else {
                activeExam = current.copy(remainingSeconds = current.remainingSeconds - 1)
            }
        }
    }

    fun startPreviewExam(title: String, subjectFilter: String, durationMinutes: Int, navigate: Boolean = true) {
        val pool = questions.filter { q ->
            subjectFilter == "All" ||
                (subjectFilter == "Science" && q.subject in listOf("Physics", "Chemistry", "Biology")) ||
                q.subject.equals(subjectFilter, ignoreCase = true)
        }.ifEmpty { questions }
        activeExam = ActiveExamState(
            isActive = true,
            isSubmitted = false,
            title = title,
            subject = subjectFilter,
            durationMinutes = durationMinutes,
            remainingSeconds = (durationMinutes * 60).coerceAtLeast(60),
            currentIndex = 0,
            questions = pool
        )
        if (navigate) {
            backStack = backStack + AppDestination.ExamSimulator(title, subjectFilter, durationMinutes)
        }
    }

    fun navigateTo(dest: AppDestination) {
        backStack = backStack + dest
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            if (destination is AppDestination.ExamSimulator && activeExam.isActive) {
                activeExam = ActiveExamState()
            }
            backStack = backStack.dropLast(1)
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        navigateBack()
    }

    val subjectPerf = remember(questions) {
        questions.groupBy { it.subject }.map { (subject, items) ->
            val attempted = items.sumOf { it.attemptedCount }.coerceAtLeast(1)
            val correct = items.sumOf { it.correctCount }
            val hasAttempts = items.any { it.attemptedCount > 0 }
            val accuracy = if (hasAttempts) ((correct.toFloat() / attempted) * 100).toInt().coerceIn(0, 100) else 0
            SubjectPerformance(subject, accuracy, if (hasAttempts) attempted else 0, correct)
        }.sortedByDescending { it.accuracy }
    }

    val chapterAcc = remember(questions) {
        questions.groupBy { it.chapter }.map { (chapter, items) ->
            val attempted = items.sumOf { it.attemptedCount }
            val correct = items.sumOf { it.correctCount }
            val acc = if (attempted > 0) ((correct.toFloat() / attempted) * 100).toInt().coerceIn(0, 100) else 50
            ChapterAccuracy(chapter, items.firstOrNull()?.subject ?: "General", acc, attempted)
        }.sortedBy { it.accuracy }
    }

    val badges = remember(profile, examAttempts, dailyQuizBestPercent) {
        listOf(
            AchievementBadge("First Test Completed", "Complete at least 1 mock test", examAttempts.isNotEmpty(), "timer"),
            AchievementBadge("7-Day Learning Streak", "Maintain a 7+ day study streak", profile.streakDays >= 7, "flame"),
            AchievementBadge("Chapter Master", "Complete 10+ chapters", profile.completedChapters >= 10, "book"),
            AchievementBadge("Perfect Score", "Score 100% in any mock test", examAttempts.any { it.scorePercent == 100 }, "trophy"),
            AchievementBadge("Quiz Champion", "Score 80%+ in Daily Quiz", dailyQuizBestPercent >= 80, "bolt"),
            AchievementBadge("Consistent Learner", "Earn 500+ XP or 3+ day streak", profile.xpPoints >= 500 || profile.streakDays >= 3, "star")
        )
    }

    val leaderboard = remember(profile) {
        listOf(
            LeaderboardEntry(1, profile.name, "Class ${profile.gradeClass} • ${profile.board}", profile.xpPoints, profile.streakDays, isCurrentUser = true)
        )
    }

    EduLiftTheme(darkTheme = isDarkMode) {
        val edu = LocalEduColors.current
        val showChrome = destination == AppDestination.Root

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            EduGradientBackground {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (showChrome) {
                            Surface(
                                color = ElectricBlue.copy(alpha = 0.18f),
                                border = BorderStroke(0.5.dp, CyanGlow.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = Icons.Default.AccountCircle,
                                            contentDescription = null,
                                            tint = edu.accentCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Preview Mode (No Login) • Local data only",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                    TextButton(
                                        onClick = onRequestSignIn,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("preview_sign_in_button")
                                    ) {
                                        Text("Sign In", color = CyanGlow, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (showChrome && !useRail) {
                            NavigationBar(
                                containerColor = edu.glassFill,
                                tonalElevation = 0.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val icon = when (tab) {
                                        AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                        AppTab.PRACTICE -> if (selected) Icons.Filled.Quiz else Icons.Outlined.Quiz
                                        AppTab.CLASSES -> if (selected) Icons.Filled.Videocam else Icons.Outlined.Videocam
                                        AppTab.AI_TUTOR -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                                        AppTab.MORE -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            activeTab = tab
                                            backStack = listOf(AppDestination.Root)
                                        },
                                        icon = { Icon(icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showChrome && useRail) {
                            NavigationRail(containerColor = edu.glassFill) {
                                AppTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val icon = when (tab) {
                                        AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                        AppTab.PRACTICE -> if (selected) Icons.Filled.Quiz else Icons.Outlined.Quiz
                                        AppTab.CLASSES -> if (selected) Icons.Filled.Videocam else Icons.Outlined.Videocam
                                        AppTab.AI_TUTOR -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                                        AppTab.MORE -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            activeTab = tab
                                            backStack = listOf(AppDestination.Root)
                                        },
                                        icon = { Icon(icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp)
                            ) {
                                Crossfade(targetState = destination, label = "preview_route_crossfade") { dest ->
                                    when (dest) {
                                        AppDestination.Root -> {
                                            when (activeTab) {
                                                AppTab.HOME -> HomeDashboardScreen(
                                                    profile = profile,
                                                    isDarkMode = isDarkMode,
                                                    scheduleItems = scheduleItems,
                                                    upcomingClasses = liveClasses,
                                                    recentAttempts = examAttempts,
                                                    onToggleDarkMode = { isDarkMode = !isDarkMode },
                                                    onUpdateClassBoard = { grade, board ->
                                                        profile = profile.copy(gradeClass = grade, board = board)
                                                        toast("Updated to Class $grade • $board (Preview)")
                                                    },
                                                    onToggleSchedule = { idx ->
                                                        scheduleItems = scheduleItems.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(isCompleted = !item.isCompleted) else item
                                                        }
                                                    },
                                                    onSelectTab = { tab ->
                                                        activeTab = tab
                                                        backStack = listOf(AppDestination.Root)
                                                    },
                                                    onNavigate = ::navigateTo,
                                                    onStartQuickExam = {
                                                        activeExam = ActiveExamState()
                                                        navigateTo(AppDestination.ExamSimulator())
                                                    },
                                                    studyPlan = studyPlan,
                                                    unlockedBadgesCount = badges.count { it.unlocked },
                                                    hidePublicProfile = profile.hidePublicProfile
                                                )
                                                AppTab.PRACTICE -> QuestionBankScreen(
                                                    questions = questions,
                                                    onToggleBookmark = { q ->
                                                        questions = questions.map {
                                                            if (it.id == q.id) it.copy(isBookmarked = !it.isBookmarked) else it
                                                        }
                                                    },
                                                    onRecordAttempt = { q, isCorrect ->
                                                        questions = questions.map {
                                                            if (it.id == q.id) it.copy(
                                                                attemptedCount = it.attemptedCount + 1,
                                                                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                                                                lastWrong = !isCorrect
                                                            ) else it
                                                        }
                                                        if (isCorrect) {
                                                            awardPreviewXp(15, 2)
                                                            toast("Correct! +15 XP (Preview)")
                                                        } else {
                                                            toast("Saved to Smart Revision mistakes list")
                                                        }
                                                    },
                                                    onLaunchTimedMock = { subj ->
                                                        activeExam = ActiveExamState()
                                                        navigateTo(AppDestination.ExamSimulator("$subj Smart Mock", subj, 60))
                                                    }
                                                )
                                                AppTab.CLASSES -> LiveClassroomScreen(
                                                    classes = liveClasses,
                                                    chatMessages = chatMessages,
                                                    livePoll = livePoll,
                                                    isScreenSharing = isScreenSharing,
                                                    handRaised = handRaised,
                                                    onToggleReminder = { c ->
                                                        liveClasses = liveClasses.map {
                                                            if (it.id == c.id) it.copy(isReminderSet = !it.isReminderSet) else it
                                                        }
                                                    },
                                                    onMarkAttended = { c ->
                                                        if (!c.isAttended) {
                                                            liveClasses = liveClasses.map {
                                                                if (it.id == c.id) it.copy(isAttended = true, attendees = it.attendees + 1) else it
                                                            }
                                                            awardPreviewXp(30, 10)
                                                            toast("Attendance marked (Preview)")
                                                        }
                                                    },
                                                    onToggleNotesDownload = { c ->
                                                        liveClasses = liveClasses.map {
                                                            if (it.id == c.id) it.copy(isNotesDownloaded = !it.isNotesDownloaded) else it
                                                        }
                                                    },
                                                    onSendChat = { classId, text, isDoubt ->
                                                        chatMessages = chatMessages + ClassChatMessageEntity(
                                                            id = chatMessages.size + 1,
                                                            classId = classId,
                                                            senderName = profile.name,
                                                            senderRole = "STUDENT",
                                                            message = text,
                                                            isDoubt = isDoubt
                                                        )
                                                    },
                                                    onVotePoll = { optId ->
                                                        if (livePoll.selectedOptionId == null) {
                                                            livePoll = livePoll.copy(
                                                                selectedOptionId = optId,
                                                                options = livePoll.options.map {
                                                                    if (it.id == optId) it.copy(votes = it.votes + 1) else it
                                                                }
                                                            )
                                                        }
                                                    },
                                                    onToggleScreenShare = { isScreenSharing = !isScreenSharing },
                                                    onToggleHandRaise = { handRaised = !handRaised }
                                                )
                                                AppTab.AI_TUTOR -> {
                                                    val eduAskState by previewEduAskVm.uiState.collectAsStateWithLifecycle()
                                                    LaunchedEffect(notes, questions, profile.gradeClass, profile.board) {
                                                        previewEduAskVm.updateLibraryCorpus(
                                                            notes = notes,
                                                            questions = questions,
                                                            gradeClass = profile.gradeClass,
                                                            board = profile.board
                                                        )
                                                    }
                                                    EduAskScreen(
                                                        state = eduAskState,
                                                        onSelectThread = previewEduAskVm::selectThread,
                                                        onNewChat = previewEduAskVm::startNewChat,
                                                        onRenameThread = previewEduAskVm::renameThread,
                                                        onTogglePinThread = previewEduAskVm::togglePinThread,
                                                        onDeleteThread = previewEduAskVm::deleteThread,
                                                        onLanguageChange = previewEduAskVm::setLanguage,
                                                        onModeChange = previewEduAskVm::setMode,
                                                        onDifficultyChange = previewEduAskVm::setDifficulty,
                                                        onSubjectChange = previewEduAskVm::setSubject,
                                                        onChapterChange = previewEduAskVm::setChapter,
                                                        onToggleHintsOnlyLock = previewEduAskVm::toggleHintsOnlyLock,
                                                        onSendPrompt = previewEduAskVm::sendPrompt,
                                                        onStopStreaming = previewEduAskVm::stopStreaming,
                                                        onResumeCheckpoint = previewEduAskVm::resumeCheckpoint,
                                                        onSwitchBranch = previewEduAskVm::switchBranch,
                                                        onRegenerateMessage = previewEduAskVm::regenerateAssistant,
                                                        onContinueMessage = previewEduAskVm::continueMessage,
                                                        onEditAndBranch = previewEduAskVm::editAndBranch,
                                                        onSaveArtifactVersion = previewEduAskVm::saveArtifactVersion,
                                                        onDismissNotice = previewEduAskVm::dismissNotice,
                                                        onRequestSignIn = onRequestSignIn
                                                    )
                                                }
                                                AppTab.MORE -> MoreHubScreen(
                                                    profile = profile,
                                                    isDarkMode = isDarkMode,
                                                    onToggleDarkMode = { isDarkMode = !isDarkMode },
                                                    onNavigate = ::navigateTo,
                                                    onSignOut = onRequestSignIn,
                                                    isPreviewMode = true
                                                )
                                            }
                                        }
                                        AppDestination.PyqHub -> PyqAndPapersScreen(
                                            initialTab = 0,
                                            papers = papers,
                                            questions = questions,
                                            onBack = ::navigateBack,
                                            onToggleDownload = { p ->
                                                papers = papers.map { if (it.id == p.id) it.copy(isDownloaded = !it.isDownloaded) else it }
                                            },
                                            onStartPaperExam = { p -> startPreviewExam(p.title, p.subject, p.durationMinutes) }
                                        )
                                        AppDestination.SamplePapers -> PyqAndPapersScreen(
                                            initialTab = 1,
                                            papers = papers,
                                            questions = questions,
                                            onBack = ::navigateBack,
                                            onToggleDownload = { p ->
                                                papers = papers.map { if (it.id == p.id) it.copy(isDownloaded = !it.isDownloaded) else it }
                                            },
                                            onStartPaperExam = { p -> startPreviewExam(p.title, p.subject, p.durationMinutes) }
                                        )
                                        is AppDestination.ExamSimulator -> SmartExamScreen(
                                            examState = activeExam,
                                            defaultTitle = dest.title,
                                            defaultSubject = dest.subjectFilter,
                                            onStartExam = { title, subj, mins -> startPreviewExam(title, subj, mins, navigate = false) },
                                            onSelectAnswer = { qId, ans ->
                                                activeExam = activeExam.copy(selectedAnswers = activeExam.selectedAnswers + (qId to ans))
                                            },
                                            onToggleReview = { qId ->
                                                val next = if (qId in activeExam.markedForReview) activeExam.markedForReview - qId else activeExam.markedForReview + qId
                                                activeExam = activeExam.copy(markedForReview = next)
                                            },
                                            onJumpToQuestion = { idx ->
                                                activeExam = activeExam.copy(currentIndex = idx.coerceIn(0, (activeExam.questions.size - 1).coerceAtLeast(0)))
                                            },
                                            onSubmitExam = { submitPreviewExam(autoSubmitted = false) },
                                            onResetAndBack = {
                                                activeExam = ActiveExamState()
                                                navigateBack()
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.VideoLectures -> VideoAndNotesScreen(
                                            initialTab = 0,
                                            lectures = lectures,
                                            notes = notes,
                                            onBack = ::navigateBack,
                                            onUpdateLectureProgress = { l, pct ->
                                                lectures = lectures.map { if (it.id == l.id) it.copy(progressPercent = pct) else it }
                                            },
                                            onToggleLectureNotesDownload = { l ->
                                                lectures = lectures.map { if (it.id == l.id) it.copy(isNotesDownloaded = !it.isNotesDownloaded) else it }
                                            },
                                            onToggleNoteBookmark = { n ->
                                                notes = notes.map { if (it.id == n.id) it.copy(isBookmarked = !it.isBookmarked) else it }
                                            },
                                            onToggleNoteDownload = { n ->
                                                notes = notes.map { if (it.id == n.id) it.copy(isDownloaded = !it.isDownloaded) else it }
                                            },
                                            onOpenPyq = { navigateTo(AppDestination.PyqHub) },
                                            onOpenSamplePapers = { navigateTo(AppDestination.SamplePapers) }
                                        )
                                        AppDestination.NotesLibrary -> VideoAndNotesScreen(
                                            initialTab = 1,
                                            lectures = lectures,
                                            notes = notes,
                                            onBack = ::navigateBack,
                                            onUpdateLectureProgress = { l, pct ->
                                                lectures = lectures.map { if (it.id == l.id) it.copy(progressPercent = pct) else it }
                                            },
                                            onToggleLectureNotesDownload = { l ->
                                                lectures = lectures.map { if (it.id == l.id) it.copy(isNotesDownloaded = !it.isNotesDownloaded) else it }
                                            },
                                            onToggleNoteBookmark = { n ->
                                                notes = notes.map { if (it.id == n.id) it.copy(isBookmarked = !it.isBookmarked) else it }
                                            },
                                            onToggleNoteDownload = { n ->
                                                notes = notes.map { if (it.id == n.id) it.copy(isDownloaded = !it.isDownloaded) else it }
                                            },
                                            onOpenPyq = { navigateTo(AppDestination.PyqHub) },
                                            onOpenSamplePapers = { navigateTo(AppDestination.SamplePapers) }
                                        )
                                        AppDestination.Analytics -> AnalyticsAndGamificationScreen(
                                            initialTab = 0,
                                            profile = profile,
                                            subjectPerformance = subjectPerf,
                                            chapterAccuracies = chapterAcc,
                                            attempts = examAttempts,
                                            badges = badges,
                                            leaderboard = leaderboard,
                                            weeklyRewardClaimed = false,
                                            onClaimWeeklyReward = { toast("Sign in with Google to claim cloud XP rewards") },
                                            onBack = ::navigateBack,
                                            onOpenRankPredictor = { navigateTo(AppDestination.RankPredictor) },
                                            focusMinutesWeek = focusSessions.filterNot { it.sessionType.endsWith("BREAK") }.sumOf { it.durationMinutes }
                                        )
                                        AppDestination.Gamification -> AnalyticsAndGamificationScreen(
                                            initialTab = 1,
                                            profile = profile,
                                            subjectPerformance = subjectPerf,
                                            chapterAccuracies = chapterAcc,
                                            attempts = examAttempts,
                                            badges = badges,
                                            leaderboard = leaderboard,
                                            weeklyRewardClaimed = false,
                                            onClaimWeeklyReward = { toast("Sign in with Google to claim cloud XP rewards") },
                                            onBack = ::navigateBack,
                                            onOpenRankPredictor = { navigateTo(AppDestination.RankPredictor) },
                                            focusMinutesWeek = focusSessions.filterNot { it.sessionType.endsWith("BREAK") }.sumOf { it.durationMinutes }
                                        )
                                        AppDestination.AdminTeacherPanel -> AdminTeacherPanelScreen(
                                            profile = profile,
                                            totalQuestions = questions.size,
                                            totalPapers = papers.size,
                                            totalClasses = liveClasses.size,
                                            managedUsers = emptyList(),
                                            pendingDoubts = chatMessages.filter { it.isDoubt && !it.isAnswered },
                                            founders = founders,
                                            communityReports = emptyList(),
                                            isSeeding = false,
                                            onSeedCatalog = { toast("Sign in as Admin to seed Firestore") },
                                            onSaveFounder = { updated ->
                                                founders = founders.map { if (it.id == updated.id) updated else it }
                                                toast("Updated locally (Sign in as Admin to save to cloud)")
                                            },
                                            onPostAnnouncement = { title, body, category ->
                                                announcements = listOf(
                                                    FirestoreAnnouncement(
                                                        id = "preview_${announcements.size + 1}",
                                                        title = title,
                                                        body = body,
                                                        category = category,
                                                        authorName = profile.name
                                                    )
                                                ) + announcements
                                                toast("Published in local preview (Sign in as Admin to publish globally)")
                                            },
                                            onResolveReport = {},
                                            onDeleteReportedPost = { _, _ -> },
                                            onRoleSwitch = { role -> profile = profile.copy(roleName = role.name) },
                                            onUploadQuestion = { q ->
                                                questions = listOf(q.copy(id = questions.size + 1, docId = "preview_q_${questions.size + 1}")) + questions
                                                toast("Added to local preview")
                                            },
                                            onUploadPaper = { p ->
                                                papers = listOf(p.copy(id = papers.size + 1, docId = "preview_p_${papers.size + 1}")) + papers
                                                toast("Added to local preview")
                                            },
                                            onScheduleClass = { c ->
                                                liveClasses = listOf(c.copy(id = liveClasses.size + 1, docId = "preview_c_${liveClasses.size + 1}")) + liveClasses
                                                toast("Scheduled in local preview")
                                            },
                                            onUploadNote = { n ->
                                                notes = listOf(n.copy(id = notes.size + 1, docId = "preview_n_${notes.size + 1}")) + notes
                                                toast("Added to local preview")
                                            },
                                            onAnswerDoubt = { _, _ -> },
                                            onAddManagedUser = { toast("Sign in as Admin to manage cloud roster") },
                                            onDeleteManagedUser = { toast("Sign in as Admin to manage cloud roster") },
                                            onLaunchCustomTest = { subj -> startPreviewExam("Preview Test: $subj", subj, 30) },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.AboutFounders -> AboutAndFoundersScreen(
                                            founders = founders,
                                            announcements = announcements,
                                            isAdminOrTeacher = false,
                                            onEditFoundersClick = { navigateTo(AppDestination.AdminTeacherPanel) },
                                            onBack = ::navigateBack,
                                            isGuestPreview = announcements.isEmpty(),
                                            guestUpdates = PREVIEW_RELEASE_UPDATES
                                        )
                                        AppDestination.Community -> CommunityScreen(
                                            posts = communityPosts,
                                            currentUserId = profile.userId,
                                            isAdminOrTeacher = false,
                                            onCreatePost = { category, subject, chapter, title, body ->
                                                communityPosts = listOf(
                                                    FirestoreCommunityPost(
                                                        id = "preview_post_${communityPosts.size + 1}",
                                                        userId = profile.userId,
                                                        authorName = profile.name,
                                                        authorRole = "STUDENT",
                                                        category = category,
                                                        subject = subject,
                                                        chapter = chapter,
                                                        title = title,
                                                        body = body
                                                    )
                                                ) + communityPosts
                                                toast("Posted locally in preview (Sign in to publish to everyone)")
                                            },
                                            onDeletePost = { id -> communityPosts = communityPosts.filterNot { it.id == id } },
                                            onReportPost = { _, _, _ -> toast("Sign in with Google to submit moderation reports") },
                                            onBack = ::navigateBack,
                                            onCreatePostWithResource = { category, subject, chapter, title, body, resourceUrl ->
                                                communityPosts = listOf(
                                                    FirestoreCommunityPost(
                                                        id = "preview_post_${communityPosts.size + 1}",
                                                        userId = profile.userId,
                                                        authorName = profile.name,
                                                        authorRole = "STUDENT",
                                                        category = category,
                                                        subject = subject,
                                                        chapter = chapter,
                                                        title = title,
                                                        body = body,
                                                        resourceUrl = resourceUrl
                                                    )
                                                ) + communityPosts
                                                toast("Posted locally in preview (Sign in to publish to everyone)")
                                            },
                                            repliesByPost = repliesByPost,
                                            onOpenReplies = {},
                                            onAddReply = { postId, body, resourceUrl ->
                                                val newReply = FirestoreCommunityReply(
                                                    id = "preview_reply_${System.nanoTime()}",
                                                    postId = postId,
                                                    userId = profile.userId,
                                                    authorName = profile.name,
                                                    authorRole = "STUDENT",
                                                    body = body,
                                                    resourceUrl = resourceUrl
                                                )
                                                val existing = repliesByPost[postId].orEmpty()
                                                repliesByPost = repliesByPost + (postId to (existing + newReply))
                                                communityPosts = communityPosts.map { p ->
                                                    if (p.id == postId) p.copy(replyCount = p.replyCount + 1) else p
                                                }
                                                toast("Answer added locally in preview")
                                            }
                                        )
                                        AppDestination.DailyQuiz -> DailyQuizScreen(
                                            allQuestions = questions,
                                            leaderboardEntries = emptyList(),
                                            profile = profile,
                                            todayDateKey = todayDateKey,
                                            currentUserId = profile.userId,
                                            onQuizCompleted = { score, total, seconds ->
                                                val pct = ((score.toFloat() / total.coerceAtLeast(1)) * 100).toInt()
                                                if (pct > dailyQuizBestPercent) dailyQuizBestPercent = pct
                                                awardPreviewXp(50 + score * 5, (seconds / 60).coerceAtLeast(3))
                                                toast("Scored $score/$total ($pct%) — Sign in to join global leaderboard")
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.SmartRevision -> SmartRevisionScreen(
                                            questions = questions,
                                            notes = notes,
                                            chapterAccuracies = chapterAcc,
                                            onStartQuickRevisionTest = { title, pool ->
                                                activeExam = ActiveExamState(
                                                    isActive = true,
                                                    isSubmitted = false,
                                                    title = title,
                                                    subject = "Revision",
                                                    durationMinutes = (pool.size * 2).coerceIn(10, 60),
                                                    remainingSeconds = (pool.size * 2).coerceIn(10, 60) * 60,
                                                    questions = pool
                                                )
                                                navigateTo(AppDestination.ExamSimulator(title, "Revision", (pool.size * 2).coerceIn(10, 60)))
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.CareerNavigator -> CareerNavigatorScreen(
                                            gradeClass = profile.gradeClass,
                                            careerProfile = careerProfile,
                                            onSaveCareerProfile = { updated ->
                                                careerProfile = updated
                                                toast("Career profile saved locally in preview")
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.RankPredictor -> RankPredictorScreen(
                                            attempts = examAttempts,
                                            subjectPerformance = subjectPerf,
                                            chapterAccuracies = chapterAcc,
                                            onStartMockTest = {
                                                activeExam = ActiveExamState()
                                                navigateTo(AppDestination.ExamSimulator())
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.FocusRoom -> FocusRoomScreen(
                                            dailyGoalMinutes = profile.dailyGoalMinutes,
                                            studiedMinutesToday = profile.studiedMinutesToday,
                                            sessions = focusSessions,
                                            onCompleteSession = { label, subject, minutes, sessionType ->
                                                val dayLabel = SimpleDateFormat("EEE", Locale.US).format(Date())
                                                val session = FirestoreFocusSession(
                                                    id = "preview_focus_${focusSessions.size + 1}",
                                                    userId = profile.userId,
                                                    label = label,
                                                    subject = subject,
                                                    durationMinutes = minutes,
                                                    sessionType = sessionType,
                                                    dateKey = todayDateKey,
                                                    dayLabel = dayLabel
                                                )
                                                focusSessions = listOf(session) + focusSessions
                                                if (!sessionType.endsWith("BREAK")) {
                                                    val xp = (minutes / 5).coerceIn(5, 60)
                                                    awardPreviewXp(xp, minutes)
                                                    toast("Focus session logged locally! +$xp XP")
                                                } else {
                                                    toast("Break completed!")
                                                }
                                            },
                                            onUpdateDailyGoal = { mins ->
                                                profile = profile.copy(dailyGoalMinutes = mins)
                                                toast("Daily goal updated to $mins mins (Preview)")
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.NationalLeaderboard -> NationalLeaderboardScreen(
                                            profile = profile,
                                            currentUserId = profile.userId,
                                            unlockedBadgesCount = badges.count { it.unlocked },
                                            selectedPeriod = selectedLeaderboardPeriod,
                                            dailyQuizEntries = emptyList(),
                                            rankedProfiles = emptyList(),
                                            hidePublicProfile = profile.hidePublicProfile,
                                            onSelectPeriod = { selectedLeaderboardPeriod = it },
                                            onToggleHideProfile = { hide ->
                                                profile = profile.copy(hidePublicProfile = hide)
                                                toast(if (hide) "Public profile hidden (Preview)" else "Public profile visible (Preview)")
                                            },
                                            onBack = ::navigateBack
                                        )
                                        AppDestination.StudyPlanner -> StudyPlannerScreen(
                                            defaultGrade = profile.gradeClass,
                                            currentPlan = studyPlan,
                                            isGenerating = false,
                                            isLiveAiAvailable = false,
                                            onGeneratePlan = { grade, subjects, examDateKey, dailyHours, useAi ->
                                                val weakTopics = chapterAcc
                                                    .filter { it.attempts > 0 && it.accuracy < 70 }
                                                    .take(4)
                                                    .map { "${it.subject}: ${it.chapter}" }
                                                studyPlan = StudyPlannerEngine.generateLocalSchedule(
                                                    gradeClass = grade,
                                                    subjects = subjects,
                                                    examDateKey = examDateKey,
                                                    dailyHours = dailyHours,
                                                    weakTopics = weakTopics
                                                )
                                                toast(
                                                    if (useAi) "Sign in for Gemini AI plans — generated Smart Timetable locally!"
                                                    else "Smart Timetable generated locally!"
                                                )
                                            },
                                            onToggleItemComplete = { itemId ->
                                                val current = studyPlan ?: return@StudyPlannerScreen
                                                val nextItems = current.items.map {
                                                    if (it.id == itemId) it.copy(completed = !it.completed) else it
                                                }
                                                studyPlan = current.copy(items = nextItems)
                                                if (nextItems.firstOrNull { it.id == itemId }?.completed == true) {
                                                    awardPreviewXp(15, 5)
                                                }
                                            },
                                            onAutoAdjust = {
                                                val current = studyPlan ?: return@StudyPlannerScreen
                                                studyPlan = StudyPlannerEngine.autoAdjustSchedule(current)
                                                toast("Pending topics auto-adjusted!")
                                            },
                                            onBack = ::navigateBack
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
