package com.example.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AppDestination
import com.example.data.model.AppTab
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.EduGradientBackground
import com.example.ui.screens.AboutAndFoundersScreen
import com.example.ui.screens.AdminTeacherPanelScreen
import com.example.ui.screens.AnalyticsAndGamificationScreen
import com.example.ui.screens.EduAskScreen
import com.example.ui.screens.AuthScreen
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
import com.example.ui.theme.EduLiftTheme
import com.example.ui.theme.LocalEduColors
import com.example.ui.viewmodel.EduAskViewModel
import com.example.ui.viewmodel.EduLiftViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

import androidx.compose.foundation.layout.windowInsetsPadding
import com.example.data.model.DefaultFounders

private val GUEST_RELEASE_UPDATES = listOf(
    "New Feature" to "Founder Corner (Meet Our Founders) with @thakur_sambhav_singh & @thakursuraj_5, official Instagram links, and editable Admin settings.",
    "New Feature" to "Student Community forum with chapter-wise filtering, doubts, study tips, achievements, and moderation reporting.",
    "New Feature" to "Daily Quiz Challenge (10 questions daily, countdown timer, explanations, XP/streak & live leaderboard).",
    "New Feature" to "Smart Revision Mode covering weak chapters, mistakes, bookmarks, formulas, definitions, and quick revision tests.",
    "Update" to "Achievements & downloadable PDF certificates for real unlocked milestones (zero fake stats).",
    "Update" to "Firestore performance & security upgrade: paginated feeds, query limits, composite indexes, atomic WriteBatches, and hardened ownership rules."
)

@Composable
fun EduLiftApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var showSignInScreen by remember { mutableStateOf(false) }
    var showGuestUpdates by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        if (showSignInScreen) {
            EduLiftTheme(darkTheme = true) {
                if (showGuestUpdates) {
                    BackHandler { showGuestUpdates = false }
                    EduGradientBackground {
                        AboutAndFoundersScreen(
                            founders = DefaultFounders.list,
                            announcements = emptyList(),
                            isAdminOrTeacher = false,
                            onEditFoundersClick = {},
                            onBack = { showGuestUpdates = false },
                            isGuestPreview = true,
                            guestUpdates = GUEST_RELEASE_UPDATES,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        )
                    }
                } else {
                    BackHandler { showSignInScreen = false }
                    AuthScreen(
                        onAuthSuccess = {
                            showSignInScreen = false
                            showGuestUpdates = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onOpenUpdatesPreview = {
                            showSignInScreen = false
                        },
                        updatesButtonLabel = "Continue Without Login (Preview)"
                    )
                }
            }
        } else {
            EduLiftPreviewContent(
                onRequestSignIn = {
                    showSignInScreen = true
                    showGuestUpdates = false
                }
            )
        }
        return
    }

    val uid = user.uid
    val app = context.applicationContext as Application

    key(uid) {
        val factory = remember(app, uid) {
            viewModelFactory {
                initializer {
                    EduLiftViewModel(app, uid)
                }
            }
        }
        val viewModel: EduLiftViewModel = viewModel(key = uid, factory = factory)

        val eduAskFactory = remember(app, uid) {
            viewModelFactory {
                initializer {
                    EduAskViewModel(app, uid)
                }
            }
        }
        val eduAskViewModel: EduAskViewModel = viewModel(key = "eduask_$uid", factory = eduAskFactory)

        EduLiftAuthenticatedContent(
            viewModel = viewModel,
            eduAskViewModel = eduAskViewModel,
            onSignOut = {
                signOutGoogle(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = {
                        currentUser = null
                    }
                )
            }
        )
    }
}

@Composable
private fun EduLiftAuthenticatedContent(
    viewModel: EduLiftViewModel,
    eduAskViewModel: EduAskViewModel,
    onSignOut: () -> Unit
) {
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val activeExam by viewModel.activeExam.collectAsStateWithLifecycle()
    val isAdminOrTeacher by viewModel.isAdminOrTeacher.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back handler for secondary screens when custom state navigation is active
    BackHandler(enabled = destination != AppDestination.Root) {
        if (destination is AppDestination.ExamSimulator && activeExam.isActive) {
            viewModel.resetExamState()
        }
        viewModel.navigateBack()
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
                                        onClick = { viewModel.selectTab(tab) },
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
                                        onClick = { viewModel.selectTab(tab) },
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
                                Crossfade(targetState = destination, label = "route_crossfade") { dest ->
                                    when (dest) {
                                        AppDestination.Root -> {
                                            when (activeTab) {
                                                AppTab.HOME -> {
                                                    val scheduleItems by viewModel.scheduleItems.collectAsStateWithLifecycle()
                                                    val liveClasses by viewModel.liveClasses.collectAsStateWithLifecycle()
                                                    val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
                                                    val studyPlan by viewModel.studyPlan.collectAsStateWithLifecycle()
                                                    val hidePublicProfile by viewModel.hidePublicProfile.collectAsStateWithLifecycle()
                                                    val unlockedBadgesCount = viewModel.computeBadges(profile, examAttempts).count { it.unlocked }
                                                    HomeDashboardScreen(
                                                        profile = profile,
                                                        isDarkMode = isDarkMode,
                                                        scheduleItems = scheduleItems,
                                                        upcomingClasses = liveClasses,
                                                        recentAttempts = examAttempts,
                                                        onToggleDarkMode = viewModel::toggleDarkMode,
                                                        onUpdateClassBoard = viewModel::updateStudentGradeAndBoard,
                                                        onToggleSchedule = viewModel::toggleScheduleItem,
                                                        onSelectTab = viewModel::selectTab,
                                                        onNavigate = viewModel::navigateTo,
                                                        onStartQuickExam = {
                                                            viewModel.resetExamState()
                                                            viewModel.navigateTo(AppDestination.ExamSimulator())
                                                        },
                                                        studyPlan = studyPlan,
                                                        unlockedBadgesCount = unlockedBadgesCount,
                                                        hidePublicProfile = hidePublicProfile
                                                    )
                                                }
                                                AppTab.PRACTICE -> {
                                                    val questions by viewModel.questions.collectAsStateWithLifecycle()
                                                    val hasMoreQuestions by viewModel.hasMoreQuestions.collectAsStateWithLifecycle()
                                                    val isLoadingMoreQuestions by viewModel.isLoadingMoreQuestions.collectAsStateWithLifecycle()
                                                    QuestionBankScreen(
                                                        questions = questions,
                                                        onToggleBookmark = viewModel::toggleBookmark,
                                                        onRecordAttempt = viewModel::recordQuestionAttempt,
                                                        onLaunchTimedMock = { subject ->
                                                            viewModel.resetExamState()
                                                            viewModel.navigateTo(
                                                                AppDestination.ExamSimulator(
                                                                    title = "$subject Smart Mock",
                                                                    subjectFilter = subject,
                                                                    durationMinutes = 60
                                                                )
                                                            )
                                                        },
                                                        hasMore = hasMoreQuestions,
                                                        isLoadingMore = isLoadingMoreQuestions,
                                                        onLoadMore = viewModel::loadMoreQuestions
                                                    )
                                                }
                                                AppTab.CLASSES -> {
                                                    val liveClasses by viewModel.liveClasses.collectAsStateWithLifecycle()
                                                    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
                                                    val livePoll by viewModel.livePoll.collectAsStateWithLifecycle()
                                                    val isScreenSharing by viewModel.isScreenSharing.collectAsStateWithLifecycle()
                                                    val handRaised by viewModel.handRaised.collectAsStateWithLifecycle()
                                                    LiveClassroomScreen(
                                                        classes = liveClasses,
                                                        chatMessages = chatMessages,
                                                        livePoll = livePoll,
                                                        isScreenSharing = isScreenSharing,
                                                        handRaised = handRaised,
                                                        onToggleReminder = viewModel::toggleReminder,
                                                        onMarkAttended = viewModel::markClassAttended,
                                                        onToggleNotesDownload = viewModel::toggleClassNotesDownload,
                                                        onSendChat = viewModel::sendClassChat,
                                                        onVotePoll = viewModel::votePoll,
                                                        onToggleScreenShare = viewModel::toggleScreenSharing,
                                                        onToggleHandRaise = viewModel::toggleHandRaise
                                                    )
                                                }
                                                AppTab.AI_TUTOR -> {
                                                    val eduAskState by eduAskViewModel.uiState.collectAsStateWithLifecycle()
                                                    val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
                                                    val questionsPool by viewModel.questions.collectAsStateWithLifecycle()
                                                    LaunchedEffect(studyNotes, questionsPool, profile.gradeClass, profile.board) {
                                                        eduAskViewModel.updateLibraryCorpus(
                                                            notes = studyNotes,
                                                            questions = questionsPool,
                                                            gradeClass = profile.gradeClass,
                                                            board = profile.board
                                                        )
                                                    }
                                                    EduAskScreen(
                                                        state = eduAskState,
                                                        onSelectThread = eduAskViewModel::selectThread,
                                                        onNewChat = eduAskViewModel::startNewChat,
                                                        onRenameThread = eduAskViewModel::renameThread,
                                                        onTogglePinThread = eduAskViewModel::togglePinThread,
                                                        onDeleteThread = eduAskViewModel::deleteThread,
                                                        onLanguageChange = eduAskViewModel::setLanguage,
                                                        onModeChange = eduAskViewModel::setMode,
                                                        onDifficultyChange = eduAskViewModel::setDifficulty,
                                                        onSubjectChange = eduAskViewModel::setSubject,
                                                        onChapterChange = eduAskViewModel::setChapter,
                                                        onToggleHintsOnlyLock = eduAskViewModel::toggleHintsOnlyLock,
                                                        onSendPrompt = eduAskViewModel::sendPrompt,
                                                        onStopStreaming = eduAskViewModel::stopStreaming,
                                                        onResumeCheckpoint = eduAskViewModel::resumeCheckpoint,
                                                        onSwitchBranch = eduAskViewModel::switchBranch,
                                                        onRegenerateMessage = eduAskViewModel::regenerateAssistant,
                                                        onContinueMessage = eduAskViewModel::continueMessage,
                                                        onEditAndBranch = eduAskViewModel::editAndBranch,
                                                        onSaveArtifactVersion = eduAskViewModel::saveArtifactVersion,
                                                        onDismissNotice = eduAskViewModel::dismissNotice
                                                    )
                                                }
                                                AppTab.MORE -> MoreHubScreen(
                                                    profile = profile,
                                                    isDarkMode = isDarkMode,
                                                    onToggleDarkMode = viewModel::toggleDarkMode,
                                                    onNavigate = viewModel::navigateTo,
                                                    onSignOut = onSignOut
                                                )
                                            }
                                        }
                                        AppDestination.PyqHub -> {
                                            val samplePapers by viewModel.samplePapers.collectAsStateWithLifecycle()
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            PyqAndPapersScreen(
                                                initialTab = 0,
                                                papers = samplePapers,
                                                questions = questions,
                                                onBack = { viewModel.navigateBack() },
                                                onToggleDownload = viewModel::togglePaperDownload,
                                                onStartPaperExam = { paper ->
                                                    viewModel.startExam(paper.title, paper.subject, paper.durationMinutes)
                                                }
                                            )
                                        }
                                        AppDestination.SamplePapers -> {
                                            val samplePapers by viewModel.samplePapers.collectAsStateWithLifecycle()
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            PyqAndPapersScreen(
                                                initialTab = 1,
                                                papers = samplePapers,
                                                questions = questions,
                                                onBack = { viewModel.navigateBack() },
                                                onToggleDownload = viewModel::togglePaperDownload,
                                                onStartPaperExam = { paper ->
                                                    viewModel.startExam(paper.title, paper.subject, paper.durationMinutes)
                                                }
                                            )
                                        }
                                        is AppDestination.ExamSimulator -> {
                                            // Keep question pool warm while exam simulator is open
                                            viewModel.questions.collectAsStateWithLifecycle()
                                            SmartExamScreen(
                                                examState = activeExam,
                                                defaultTitle = dest.title,
                                                defaultSubject = dest.subjectFilter,
                                                onStartExam = { title, subj, mins ->
                                                    viewModel.startExam(title, subj, mins, navigate = false)
                                                },
                                                onSelectAnswer = viewModel::selectExamAnswer,
                                                onToggleReview = viewModel::toggleMarkForReview,
                                                onJumpToQuestion = viewModel::jumpToExamQuestion,
                                                onSubmitExam = { viewModel.submitExam(autoSubmitted = false) },
                                                onResetAndBack = {
                                                    viewModel.resetExamState()
                                                    viewModel.navigateBack()
                                                },
                                                onBack = {
                                                    viewModel.resetExamState()
                                                    viewModel.navigateBack()
                                                }
                                            )
                                        }
                                        AppDestination.VideoLectures -> {
                                            val videoLectures by viewModel.videoLectures.collectAsStateWithLifecycle()
                                            val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
                                            VideoAndNotesScreen(
                                                initialTab = 0,
                                                lectures = videoLectures,
                                                notes = studyNotes,
                                                onBack = { viewModel.navigateBack() },
                                                onUpdateLectureProgress = viewModel::updateVideoProgress,
                                                onToggleLectureNotesDownload = viewModel::toggleVideoNotesDownload,
                                                onToggleNoteBookmark = viewModel::toggleNoteBookmark,
                                                onToggleNoteDownload = viewModel::toggleNoteDownload,
                                                onOpenPyq = { viewModel.navigateTo(AppDestination.PyqHub) },
                                                onOpenSamplePapers = { viewModel.navigateTo(AppDestination.SamplePapers) }
                                            )
                                        }
                                        AppDestination.NotesLibrary -> {
                                            val videoLectures by viewModel.videoLectures.collectAsStateWithLifecycle()
                                            val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
                                            VideoAndNotesScreen(
                                                initialTab = 1,
                                                lectures = videoLectures,
                                                notes = studyNotes,
                                                onBack = { viewModel.navigateBack() },
                                                onUpdateLectureProgress = viewModel::updateVideoProgress,
                                                onToggleLectureNotesDownload = viewModel::toggleVideoNotesDownload,
                                                onToggleNoteBookmark = viewModel::toggleNoteBookmark,
                                                onToggleNoteDownload = viewModel::toggleNoteDownload,
                                                onOpenPyq = { viewModel.navigateTo(AppDestination.PyqHub) },
                                                onOpenSamplePapers = { viewModel.navigateTo(AppDestination.SamplePapers) }
                                            )
                                        }
                                        AppDestination.Analytics -> {
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
                                            val weeklyRewardClaimed by viewModel.weeklyRewardClaimed.collectAsStateWithLifecycle()
                                            val focusMinutesWeek by viewModel.focusMinutesWeek.collectAsStateWithLifecycle()
                                            AnalyticsAndGamificationScreen(
                                                initialTab = 0,
                                                profile = profile,
                                                subjectPerformance = viewModel.computeSubjectPerformance(questions),
                                                chapterAccuracies = viewModel.computeChapterAccuracy(questions),
                                                attempts = examAttempts,
                                                badges = viewModel.computeBadges(profile, examAttempts),
                                                leaderboard = viewModel.computeLeaderboard(profile),
                                                weeklyRewardClaimed = weeklyRewardClaimed,
                                                onClaimWeeklyReward = viewModel::claimWeeklyReward,
                                                onBack = { viewModel.navigateBack() },
                                                onOpenRankPredictor = { viewModel.navigateTo(AppDestination.RankPredictor) },
                                                focusMinutesWeek = focusMinutesWeek
                                            )
                                        }
                                        AppDestination.Gamification -> {
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
                                            val weeklyRewardClaimed by viewModel.weeklyRewardClaimed.collectAsStateWithLifecycle()
                                            val focusMinutesWeek by viewModel.focusMinutesWeek.collectAsStateWithLifecycle()
                                            AnalyticsAndGamificationScreen(
                                                initialTab = 1,
                                                profile = profile,
                                                subjectPerformance = viewModel.computeSubjectPerformance(questions),
                                                chapterAccuracies = viewModel.computeChapterAccuracy(questions),
                                                attempts = examAttempts,
                                                badges = viewModel.computeBadges(profile, examAttempts),
                                                leaderboard = viewModel.computeLeaderboard(profile),
                                                weeklyRewardClaimed = weeklyRewardClaimed,
                                                onClaimWeeklyReward = viewModel::claimWeeklyReward,
                                                onBack = { viewModel.navigateBack() },
                                                onOpenRankPredictor = { viewModel.navigateTo(AppDestination.RankPredictor) },
                                                focusMinutesWeek = focusMinutesWeek
                                            )
                                        }
                                        AppDestination.AdminTeacherPanel -> {
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            val samplePapers by viewModel.samplePapers.collectAsStateWithLifecycle()
                                            val liveClasses by viewModel.liveClasses.collectAsStateWithLifecycle()
                                            val managedUsers by viewModel.managedUsers.collectAsStateWithLifecycle()
                                            val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
                                            val founders by viewModel.founders.collectAsStateWithLifecycle()
                                            val communityReports by viewModel.communityReports.collectAsStateWithLifecycle()
                                            val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()
                                            AdminTeacherPanelScreen(
                                                profile = profile,
                                                totalQuestions = questions.size,
                                                totalPapers = samplePapers.size,
                                                totalClasses = liveClasses.size,
                                                managedUsers = managedUsers,
                                                pendingDoubts = chatMessages.filter { it.isDoubt && !it.isAnswered },
                                                founders = founders,
                                                communityReports = communityReports,
                                                isSeeding = isSeeding,
                                                onSeedCatalog = viewModel::seedCatalogToFirestore,
                                                onSaveFounder = viewModel::saveFounderProfile,
                                                onPostAnnouncement = viewModel::addAnnouncement,
                                                onResolveReport = viewModel::resolveCommunityReport,
                                                onDeleteReportedPost = viewModel::deleteReportedPost,
                                                onRoleSwitch = viewModel::updateUserRole,
                                                onUploadQuestion = viewModel::uploadQuestion,
                                                onUploadPaper = viewModel::uploadSamplePaper,
                                                onScheduleClass = viewModel::scheduleLiveClass,
                                                onUploadNote = viewModel::uploadNote,
                                                onAnswerDoubt = viewModel::answerStudentDoubt,
                                                onAddManagedUser = viewModel::addManagedUser,
                                                onDeleteManagedUser = viewModel::deleteManagedUser,
                                                onLaunchCustomTest = { subj ->
                                                    viewModel.startExam("Teacher Test: $subj", subj, 30)
                                                },
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.AboutFounders -> {
                                            val founders by viewModel.founders.collectAsStateWithLifecycle()
                                            val announcements by viewModel.announcements.collectAsStateWithLifecycle()
                                            AboutAndFoundersScreen(
                                                founders = founders,
                                                announcements = announcements,
                                                isAdminOrTeacher = isAdminOrTeacher,
                                                onEditFoundersClick = { viewModel.navigateTo(AppDestination.AdminTeacherPanel) },
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.Community -> {
                                            val communityPosts by viewModel.communityPosts.collectAsStateWithLifecycle()
                                            val hasMorePosts by viewModel.hasMoreCommunityPosts.collectAsStateWithLifecycle()
                                            val isLoadingMorePosts by viewModel.isLoadingMoreCommunity.collectAsStateWithLifecycle()
                                            val repliesByPost by viewModel.repliesByPost.collectAsStateWithLifecycle()
                                            CommunityScreen(
                                                posts = communityPosts,
                                                currentUserId = viewModel.currentUserId,
                                                isAdminOrTeacher = isAdminOrTeacher,
                                                onCreatePost = viewModel::createCommunityPost,
                                                onDeletePost = viewModel::deleteCommunityPost,
                                                onReportPost = viewModel::reportCommunityPost,
                                                onBack = { viewModel.navigateBack() },
                                                hasMore = hasMorePosts,
                                                isLoadingMore = isLoadingMorePosts,
                                                onLoadMore = viewModel::loadMoreCommunityPosts,
                                                onCreatePostWithResource = viewModel::createCommunityPostWithResource,
                                                repliesByPost = repliesByPost,
                                                onOpenReplies = viewModel::loadRepliesForPost,
                                                onAddReply = viewModel::addReplyToPost
                                            )
                                        }
                                        AppDestination.DailyQuiz -> {
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            val dailyQuizEntries by viewModel.dailyQuizEntries.collectAsStateWithLifecycle()
                                            DailyQuizScreen(
                                                allQuestions = questions,
                                                leaderboardEntries = dailyQuizEntries,
                                                profile = profile,
                                                todayDateKey = viewModel.todayDateKey,
                                                currentUserId = viewModel.currentUserId,
                                                onQuizCompleted = viewModel::submitDailyQuizResult,
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.SmartRevision -> {
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
                                            SmartRevisionScreen(
                                                questions = questions,
                                                notes = studyNotes,
                                                chapterAccuracies = viewModel.computeChapterAccuracy(questions),
                                                onStartQuickRevisionTest = viewModel::startCustomRevisionExam,
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.CareerNavigator -> {
                                            val careerProfile by viewModel.careerProfile.collectAsStateWithLifecycle()
                                            CareerNavigatorScreen(
                                                gradeClass = profile.gradeClass,
                                                careerProfile = careerProfile,
                                                onSaveCareerProfile = viewModel::saveCareerProfile,
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.RankPredictor -> {
                                            val questions by viewModel.questions.collectAsStateWithLifecycle()
                                            val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
                                            RankPredictorScreen(
                                                attempts = examAttempts,
                                                subjectPerformance = viewModel.computeSubjectPerformance(questions),
                                                chapterAccuracies = viewModel.computeChapterAccuracy(questions),
                                                onStartMockTest = {
                                                    viewModel.resetExamState()
                                                    viewModel.navigateTo(AppDestination.ExamSimulator())
                                                },
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.FocusRoom -> {
                                            val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
                                            FocusRoomScreen(
                                                dailyGoalMinutes = profile.dailyGoalMinutes,
                                                studiedMinutesToday = profile.studiedMinutesToday,
                                                sessions = focusSessions,
                                                onCompleteSession = viewModel::recordFocusSession,
                                                onUpdateDailyGoal = viewModel::updateDailyGoal,
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.NationalLeaderboard -> {
                                            val selectedPeriod by viewModel.leaderboardPeriod.collectAsStateWithLifecycle()
                                            val dailyQuizEntries by viewModel.dailyQuizEntries.collectAsStateWithLifecycle()
                                            val rankedProfiles by viewModel.rankedLeaderboardProfiles.collectAsStateWithLifecycle()
                                            val hidePublicProfile by viewModel.hidePublicProfile.collectAsStateWithLifecycle()
                                            val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
                                            LaunchedEffect(Unit) { viewModel.syncLeaderboardSnapshot() }
                                            NationalLeaderboardScreen(
                                                profile = profile,
                                                currentUserId = viewModel.currentUserId,
                                                unlockedBadgesCount = viewModel.computeBadges(profile, examAttempts).count { it.unlocked },
                                                selectedPeriod = selectedPeriod,
                                                dailyQuizEntries = dailyQuizEntries,
                                                rankedProfiles = rankedProfiles,
                                                hidePublicProfile = hidePublicProfile,
                                                onSelectPeriod = viewModel::selectLeaderboardPeriod,
                                                onToggleHideProfile = viewModel::toggleHidePublicProfile,
                                                onBack = { viewModel.navigateBack() }
                                            )
                                        }
                                        AppDestination.StudyPlanner -> {
                                            val studyPlan by viewModel.studyPlan.collectAsStateWithLifecycle()
                                            val isGeneratingPlan by viewModel.isGeneratingPlan.collectAsStateWithLifecycle()
                                            StudyPlannerScreen(
                                                defaultGrade = profile.gradeClass,
                                                currentPlan = studyPlan,
                                                isGenerating = isGeneratingPlan,
                                                isLiveAiAvailable = true,
                                                onGeneratePlan = viewModel::generateStudyPlan,
                                                onToggleItemComplete = viewModel::toggleStudyPlanItem,
                                                onAutoAdjust = viewModel::autoAdjustStudyPlan,
                                                onBack = { viewModel.navigateBack() }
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
}
