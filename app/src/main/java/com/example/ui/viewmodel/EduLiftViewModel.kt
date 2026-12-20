package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FirebaseAiRepository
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
import com.example.data.model.FirestoreAttempt
import com.example.data.model.FirestoreCareerProfile
import com.example.data.model.FirestoreClassMessage
import com.example.data.model.FirestoreClassState
import com.example.data.model.FirestoreCommunityPost
import com.example.data.model.FirestoreCommunityReply
import com.example.data.model.FirestoreCommunityReport
import com.example.data.model.FirestoreDailyQuizEntry
import com.example.data.model.FirestoreFocusSession
import com.example.data.model.FirestoreLeaderboardProfile
import com.example.data.model.FirestoreLiveClass
import com.example.data.model.FirestoreManagedUser
import com.example.data.model.FirestoreNotePref
import com.example.data.model.FirestoreQuestion
import com.example.data.model.FirestoreStudyMaterial
import com.example.data.model.FirestoreTestResult
import com.example.data.model.FirestoreUserProfile
import com.example.data.model.FirestoreVideoLecture
import com.example.data.model.FirestoreVideoProgress
import com.example.data.model.FounderProfileUi
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LiveClassEntity
import com.example.data.model.LivePollState
import com.example.data.model.ManagedUserEntity
import com.example.data.model.PollOption
import com.example.data.model.QuestionEntity
import com.example.data.model.SamplePaperEntity
import com.example.data.model.ScheduleItem
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudyNoteEntity
import com.example.data.model.StudyPlanUi
import com.example.data.model.SubjectPerformance
import com.example.data.model.UserRole
import com.example.data.model.VideoLectureEntity
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.AdvancedFeaturesRepository
import com.example.data.repository.CommunityAndBrandRepository
import com.example.data.repository.EduLiftRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveExamState(
    val isActive: Boolean = false,
    val isSubmitted: Boolean = false,
    val title: String = "Smart Mock Test",
    val subject: String = "Mixed",
    val durationMinutes: Int = 60,
    val remainingSeconds: Int = 3600,
    val currentIndex: Int = 0,
    val questions: List<QuestionEntity> = emptyList(),
    val selectedAnswers: Map<Int, String> = emptyMap(),
    val markedForReview: Set<Int> = emptySet(),
    val lastResult: ExamAttemptEntity? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class EduLiftViewModel(
    application: Application,
    val currentUserId: String
) : ViewModel() {

    private val repository = EduLiftRepository(
        context = application,
        prefs = PreferencesManager(application),
        aiRepository = FirebaseAiRepository(application)
    )

    private val brandRepo = CommunityAndBrandRepository(application)
    private val advancedRepo = AdvancedFeaturesRepository(application)
    val todayDateKey: String = brandRepo.todayDateKey()

    private val _isCatalogLoading = MutableStateFlow(true)
    val isCatalogLoading: StateFlow<Boolean> = _isCatalogLoading.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    // Preview role for the Admin/Teacher studio UI (never escalates Firestore rules)
    private val _previewRoleOverride = MutableStateFlow<UserRole?>(null)

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private fun <T> Flow<T>.safeRecover(fallback: T, label: String): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val message = when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access restricted for $label."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Offline — showing cached $label until connection resumes."
            else ->
                firestoreError?.localizedMessage ?: error.localizedMessage ?: "Sync error on $label."
        }
        _syncError.value = message
        emit(fallback)
    }

    private fun buildFallbackProfile(): StudentProfileEntity {
        val user = Firebase.auth.currentUser
        return StudentProfileEntity(
            id = 1,
            userId = currentUserId,
            name = user?.displayName?.takeIf { it.isNotBlank() } ?: "Student",
            email = user?.email.orEmpty(),
            photoUrl = user?.photoUrl?.toString(),
            gradeClass = 10,
            board = "CBSE",
            dailyGoalMinutes = 120,
            studiedMinutesToday = 0,
            totalStudyHours = 0f,
            streakDays = 1,
            completedChapters = 0,
            totalChapters = 45,
            xpPoints = 0,
            weeklyChallengeDone = 0,
            weeklyChallengeTarget = 5,
            roleName = UserRole.STUDENT.name,
            isLoggedIn = true
        )
    }

    private val firestoreProfileFlow: Flow<FirestoreUserProfile?> =
        repository.observeProfile(currentUserId)
            .safeRecover(null, "profile")

    val profile: StateFlow<StudentProfileEntity> = combine(
        firestoreProfileFlow,
        _previewRoleOverride
    ) { remote, previewRole ->
        val base = if (remote != null) {
            StudentProfileEntity(
                id = 1,
                userId = remote.userId.ifBlank { currentUserId },
                name = remote.fullName.ifBlank { "Student" },
                email = remote.email,
                photoUrl = remote.photoUrl,
                gradeClass = remote.gradeClass.coerceIn(6, 12),
                board = remote.board.ifBlank { "CBSE" },
                dailyGoalMinutes = remote.dailyGoalMinutes.coerceIn(15, 720),
                studiedMinutesToday = remote.studiedMinutesToday.coerceAtLeast(0),
                totalStudyHours = remote.totalStudyHours.toFloat().coerceAtLeast(0f),
                streakDays = remote.streakDays.coerceAtLeast(0),
                completedChapters = remote.completedChapters.coerceAtLeast(0),
                totalChapters = remote.totalChapters.coerceAtLeast(1),
                xpPoints = remote.xpPoints.coerceAtLeast(0),
                weeklyChallengeDone = remote.weeklyChallengeDone.coerceAtLeast(0),
                weeklyChallengeTarget = remote.weeklyChallengeTarget.coerceAtLeast(1),
                roleName = remote.role.ifBlank { UserRole.STUDENT.name },
                hidePublicProfile = remote.hidePublicProfile,
                isLoggedIn = true
            )
        } else {
            buildFallbackProfile()
        }
        if (previewRole != null) base.copy(roleName = previewRole.name) else base
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), buildFallbackProfile())

    private val realServerRoleFlow: Flow<String> = firestoreProfileFlow
        .map { it?.role ?: UserRole.STUDENT.name }
        .distinctUntilChanged()

    private val _extraQuestions = MutableStateFlow<List<FirestoreQuestion>>(emptyList())
    private var lastQuestionSnapshot: com.google.firebase.firestore.DocumentSnapshot? = null
    private val _hasMoreQuestions = MutableStateFlow(false)
    val hasMoreQuestions: StateFlow<Boolean> = _hasMoreQuestions.asStateFlow()
    private val _isLoadingMoreQuestions = MutableStateFlow(false)
    val isLoadingMoreQuestions: StateFlow<Boolean> = _isLoadingMoreQuestions.asStateFlow()

    private val questionsFirstPageFlow: Flow<List<FirestoreQuestion>> =
        repository.observeQuestionsPage(currentUserId)
            .onEach { page ->
                _isCatalogLoading.value = false
                if (_extraQuestions.value.isEmpty()) {
                    lastQuestionSnapshot = page.lastSnapshot
                    _hasMoreQuestions.value = page.hasMore
                }
            }
            .map { it.items }
            .safeRecover(emptyList(), "questions")

    private val questionsRawFlow: Flow<List<FirestoreQuestion>> = combine(
        questionsFirstPageFlow,
        _extraQuestions
    ) { firstPage, extra ->
        val seen = HashSet<String>(firstPage.size + extra.size)
        buildList(firstPage.size + extra.size) {
            firstPage.forEach { if (seen.add(it.id)) add(it) }
            extra.forEach { if (seen.add(it.id)) add(it) }
        }
    }

    private val bookmarksFlow: Flow<Set<String>> =
        repository.observeBookmarks(currentUserId)
            .safeRecover(emptySet(), "bookmarks")

    private val attemptsFlow: Flow<Map<String, FirestoreAttempt>> =
        repository.observeAttempts(currentUserId)
            .safeRecover(emptyMap(), "attempts")

    val questions: StateFlow<List<QuestionEntity>> = combine(
        questionsRawFlow,
        bookmarksFlow,
        attemptsFlow
    ) { docs, bookmarks, attempts ->
        docs.map { q ->
            val att = attempts[q.id]
            QuestionEntity(
                id = q.id.hashCode(),
                docId = q.id,
                prompt = q.prompt,
                questionType = q.questionType,
                subject = q.subject,
                chapter = q.chapter,
                gradeClass = q.gradeClass,
                board = q.board,
                difficulty = q.difficulty,
                optionsCsv = q.optionsCsv,
                correctAnswer = q.correctAnswer,
                explanation = q.explanation,
                hint = q.hint,
                marks = q.marks,
                yearTag = q.yearTag,
                isPyq = q.pyq,
                isRepeated = q.repeated,
                isBookmarked = q.id in bookmarks,
                attemptedCount = att?.attemptedCount ?: 0,
                correctCount = att?.correctCount ?: 0,
                lastWrong = att?.lastWrong ?: false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val papersRawFlow: Flow<List<FirestoreStudyMaterial>> =
        repository.observeStudyMaterialsByKind(currentUserId, "PAPER")
            .safeRecover(emptyList(), "sample papers")

    private val notesRawFlow: Flow<List<FirestoreStudyMaterial>> =
        repository.observeStudyMaterialsByKind(currentUserId, "NOTE")
            .safeRecover(emptyList(), "study notes")

    private val notePrefsFlow: Flow<Map<String, FirestoreNotePref>> =
        repository.observeNotePrefs(currentUserId)
            .safeRecover(emptyMap(), "note preferences")

    val samplePapers: StateFlow<List<SamplePaperEntity>> = combine(
        papersRawFlow,
        notePrefsFlow
    ) { docs, prefs ->
        docs.map { p ->
            val pref = prefs[p.id]
            SamplePaperEntity(
                id = p.id.hashCode(),
                docId = p.id,
                title = p.title,
                board = p.board,
                gradeClass = p.gradeClass,
                subject = p.subject,
                year = p.year,
                durationMinutes = p.durationMinutes,
                totalMarks = p.totalMarks,
                patternLabel = p.patternLabel,
                markingScheme = p.markingScheme,
                answerKeySummary = p.answerKeySummary,
                isDownloaded = pref?.downloaded ?: false,
                isPyqPaper = p.pyqPaper,
                storageUrl = p.storageUrl
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyNotes: StateFlow<List<StudyNoteEntity>> = combine(
        notesRawFlow,
        notePrefsFlow
    ) { docs, prefs ->
        docs.map { n ->
            val pref = prefs[n.id]
            StudyNoteEntity(
                id = n.id.hashCode(),
                docId = n.id,
                title = n.title,
                subject = n.subject,
                chapter = n.chapter,
                gradeClass = n.gradeClass,
                noteType = n.noteType,
                summary = n.summary,
                contentBody = n.contentBody,
                storageUrl = n.storageUrl,
                isBookmarked = pref?.bookmarked ?: false,
                isDownloaded = pref?.downloaded ?: false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examAttempts: StateFlow<List<ExamAttemptEntity>> =
        repository.observeTestResults(currentUserId)
            .map { list -> list.map { it.toEntity() } }
            .safeRecover(emptyList(), "test results")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val liveClassesRawFlow: Flow<List<FirestoreLiveClass>> =
        repository.observeLiveClasses(currentUserId)
            .safeRecover(emptyList(), "live classes")

    private val classStatesFlow: Flow<Map<String, FirestoreClassState>> =
        repository.observeClassStates(currentUserId)
            .safeRecover(emptyMap(), "class attendance")

    val liveClasses: StateFlow<List<LiveClassEntity>> = combine(
        liveClassesRawFlow,
        classStatesFlow
    ) { docs, states ->
        docs.sortedBy {
            when (it.status) {
                "LIVE" -> 0
                "UPCOMING" -> 1
                else -> 2
            }
        }.map { c ->
            val st = states[c.id]
            LiveClassEntity(
                id = c.id.hashCode(),
                docId = c.id,
                title = c.title,
                teacherName = c.teacherName,
                subject = c.subject,
                chapter = c.chapter,
                gradeClass = c.gradeClass,
                scheduleTime = c.scheduleTime,
                status = c.status,
                attendees = c.attendees,
                notesSummary = c.notesSummary,
                meetingLink = c.meetingLink,
                recordingLink = c.recordingLink,
                isAttended = st?.attended ?: false,
                isReminderSet = st?.reminderSet ?: false,
                isNotesDownloaded = st?.notesDownloaded ?: false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val activeClassDocIdFlow: Flow<String> = liveClasses
        .map { classes ->
            classes.firstOrNull { it.status == "LIVE" }?.docId
                ?: classes.firstOrNull()?.docId.orEmpty()
        }
        .distinctUntilChanged()

    val chatMessages: StateFlow<List<ClassChatMessageEntity>> = activeClassDocIdFlow
        .flatMapLatest { classDocId ->
            if (classDocId.isBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeClassMessages(currentUserId, classDocId)
                    .map { msgs -> msgs.map { it.toEntity(classDocId) } }
                    .safeRecover(emptyList(), "classroom chat")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val videoLecturesRawFlow: Flow<List<FirestoreVideoLecture>> =
        repository.observeVideoLectures(currentUserId)
            .safeRecover(emptyList(), "video lectures")

    private val videoProgressFlow: Flow<Map<String, FirestoreVideoProgress>> =
        repository.observeVideoProgress(currentUserId)
            .safeRecover(emptyMap(), "video progress")

    val videoLectures: StateFlow<List<VideoLectureEntity>> = combine(
        videoLecturesRawFlow,
        videoProgressFlow
    ) { docs, progressMap ->
        docs.map { v ->
            val p = progressMap[v.id]
            VideoLectureEntity(
                id = v.id.hashCode(),
                docId = v.id,
                title = v.title,
                subject = v.subject,
                chapter = v.chapter,
                gradeClass = v.gradeClass,
                durationLabel = v.durationLabel,
                isShortRevision = v.shortRevision,
                teacherName = v.teacherName,
                progressPercent = p?.progressPercent ?: 0,
                keyTakeaways = v.keyTakeaways,
                videoUrl = v.videoUrl,
                isNotesDownloaded = p?.notesDownloaded ?: false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Only attach managedUsers listener for real Teacher/Admin accounts so students never hit PERMISSION_DENIED
    val managedUsers: StateFlow<List<ManagedUserEntity>> = realServerRoleFlow
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN.name || role == UserRole.TEACHER.name) {
                repository.observeManagedUsers(currentUserId)
                    .map { docs -> docs.map { it.toEntity() } }
                    .safeRecover(emptyList(), "managed users")
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isAdminOrTeacher: StateFlow<Boolean> = realServerRoleFlow
        .map { it == UserRole.ADMIN.name || it == UserRole.TEACHER.name }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Founder Corner (falls back cleanly to neutral defaults with zero invented bios)
    val founders: StateFlow<List<FounderProfileUi>> = brandRepo.observeFounders(currentUserId)
        .map { remote ->
            if (remote.isEmpty()) DefaultFounders.list
            else DefaultFounders.list.map { def ->
                val match = remote.firstOrNull { it.id == def.id }
                if (match != null) {
                    FounderProfileUi(
                        id = match.id,
                        name = match.name.ifBlank { def.name },
                        designation = match.designation.ifBlank { def.designation },
                        instagramHandle = match.instagramHandle.ifBlank { def.instagramHandle },
                        instagramUrl = match.instagramUrl.ifBlank { def.instagramUrl },
                        bio = match.bio,
                        photoUrl = match.photoUrl,
                        displayOrder = match.displayOrder
                    )
                } else def
            }
        }
        .safeRecover(DefaultFounders.list, "founders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DefaultFounders.list)

    val announcements: StateFlow<List<FirestoreAnnouncement>> = brandRepo.observeAnnouncements(currentUserId)
        .safeRecover(emptyList(), "announcements")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _extraCommunityPosts = MutableStateFlow<List<FirestoreCommunityPost>>(emptyList())
    private var lastCommunitySnapshot: com.google.firebase.firestore.DocumentSnapshot? = null
    private val _hasMoreCommunityPosts = MutableStateFlow(false)
    val hasMoreCommunityPosts: StateFlow<Boolean> = _hasMoreCommunityPosts.asStateFlow()
    private val _isLoadingMoreCommunity = MutableStateFlow(false)
    val isLoadingMoreCommunity: StateFlow<Boolean> = _isLoadingMoreCommunity.asStateFlow()

    private val communityFirstPageFlow: Flow<List<FirestoreCommunityPost>> =
        brandRepo.observeCommunityPostsPage(currentUserId)
            .onEach { page ->
                if (_extraCommunityPosts.value.isEmpty()) {
                    lastCommunitySnapshot = page.lastSnapshot
                    _hasMoreCommunityPosts.value = page.hasMore
                }
            }
            .map { it.items }
            .safeRecover(emptyList(), "community")

    val communityPosts: StateFlow<List<FirestoreCommunityPost>> = combine(
        communityFirstPageFlow,
        _extraCommunityPosts
    ) { firstPage, extra ->
        val seen = HashSet<String>(firstPage.size + extra.size)
        buildList(firstPage.size + extra.size) {
            firstPage.forEach { if (seen.add(it.id)) add(it) }
            extra.forEach { if (seen.add(it.id)) add(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communityReports: StateFlow<List<FirestoreCommunityReport>> = realServerRoleFlow
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN.name || role == UserRole.TEACHER.name) {
                brandRepo.observeCommunityReports(currentUserId)
                    .safeRecover(emptyList(), "community reports")
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyQuizEntries: StateFlow<List<FirestoreDailyQuizEntry>> = brandRepo.observeDailyQuizEntries(currentUserId, todayDateKey)
        .safeRecover(emptyList(), "daily leaderboard")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Advanced Features StateFlows (Focus Room, AI Study Planner, Career Navigator, National Leaderboard, Community Replies)
    val focusSessions: StateFlow<List<FirestoreFocusSession>> = advancedRepo.observeFocusSessions(currentUserId)
        .safeRecover(emptyList(), "focus sessions")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusMinutesWeek: StateFlow<Int> = focusSessions
        .map { list -> list.filterNot { it.sessionType.endsWith("BREAK") }.sumOf { it.durationMinutes } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val studyPlan: StateFlow<StudyPlanUi?> = advancedRepo.observeStudyPlan(currentUserId)
        .safeRecover(null, "study planner")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isGeneratingPlan = MutableStateFlow(false)
    val isGeneratingPlan: StateFlow<Boolean> = _isGeneratingPlan.asStateFlow()

    val careerProfile: StateFlow<FirestoreCareerProfile?> = advancedRepo.observeCareerProfile(currentUserId)
        .safeRecover(null, "career profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _leaderboardPeriod = MutableStateFlow(LeaderboardPeriod.DAILY)
    val leaderboardPeriod: StateFlow<LeaderboardPeriod> = _leaderboardPeriod.asStateFlow()

    val rankedLeaderboardProfiles: StateFlow<List<FirestoreLeaderboardProfile>> = _leaderboardPeriod
        .flatMapLatest { period ->
            advancedRepo.observeLeaderboardProfiles(currentUserId, period)
                .safeRecover(emptyList(), "national leaderboard")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hidePublicProfile: StateFlow<Boolean> = profile
        .map { it.hidePublicProfile }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _repliesByPost = MutableStateFlow<Map<String, List<FirestoreCommunityReply>>>(emptyMap())
    val repliesByPost: StateFlow<Map<String, List<FirestoreCommunityReply>>> = _repliesByPost.asStateFlow()
    private val replyJobs = mutableMapOf<String, Job>()

    val isDarkMode: StateFlow<Boolean> = repository.prefs.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val aiLanguage: StateFlow<String> = repository.prefs.aiLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "English")

    val weeklyRewardClaimed: StateFlow<Boolean> = firestoreProfileFlow
        .map { it?.weeklyRewardClaimed ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _backStack = MutableStateFlow<List<AppDestination>>(listOf(AppDestination.Root))
    val currentDestination: StateFlow<AppDestination> = _backStack
        .map { stack -> stack.lastOrNull() ?: AppDestination.Root }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppDestination.Root)

    private val _scheduleItems = MutableStateFlow(SeedData.todaySchedule)
    val scheduleItems: StateFlow<List<ScheduleItem>> = _scheduleItems.asStateFlow()

    private val _activeExam = MutableStateFlow(ActiveExamState())
    val activeExam: StateFlow<ActiveExamState> = _activeExam.asStateFlow()
    private var examTimerJob: Job? = null

    private val _livePoll = MutableStateFlow(
        LivePollState(
            question = "For a concave mirror, where must an object be placed to get a virtual, erect & magnified image?",
            options = listOf(
                PollOption("a", "At Infinity", 14),
                PollOption("b", "Between F and P (Pole)", 198),
                PollOption("c", "At Centre of Curvature C", 31),
                PollOption("d", "Beyond C", 22)
            )
        )
    )
    val livePoll: StateFlow<LivePollState> = _livePoll.asStateFlow()

    private val _isScreenSharing = MutableStateFlow(true)
    val isScreenSharing: StateFlow<Boolean> = _isScreenSharing.asStateFlow()

    private val _handRaised = MutableStateFlow(false)
    val handRaised: StateFlow<Boolean> = _handRaised.asStateFlow()

    private val _aiMessages = MutableStateFlow(
        listOf(
            AiMessage(
                isUser = false,
                text = "Welcome to EduLift AI Doubt Solver! Ask any Class 6–12 question in English or Hindi, or attach a question photo for live step-by-step Gemini explanations.",
                isPlaceholderResponse = false,
                followUpPrompts = listOf(
                    "Explain Ohm's law in simple words",
                    "Give a worked example of quadratics",
                    "Generate 3 practice MCQs"
                )
            )
        )
    )
    val aiMessages: StateFlow<List<AiMessage>> = _aiMessages.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfileExists(currentUserId)
            res.onFailure { err ->
                _syncError.value = err.localizedMessage ?: "Failed to initialize user profile."
                _snackbarEvents.tryEmit("Profile sync warning: ${friendlyError(err)}")
            }
        }
    }

    private fun friendlyError(error: Throwable): String {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsErr?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Action requires authorized Admin/Teacher access."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Network unavailable. Changes will sync when back online."
            else ->
                fsErr?.localizedMessage ?: error.localizedMessage ?: "Operation failed."
        }
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        _backStack.value = listOf(AppDestination.Root)
    }

    fun navigateTo(destination: AppDestination) {
        _backStack.update { it + destination }
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        return if (current.size > 1) {
            _backStack.value = current.dropLast(1)
            true
        } else {
            false
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.prefs.setDarkMode(!isDarkMode.value)
        }
    }

    fun setAiLanguage(lang: String) {
        viewModelScope.launch {
            repository.prefs.setAiLanguage(lang)
        }
    }

    fun updateStudentGradeAndBoard(grade: Int, board: String) {
        val validBoard = if (board in listOf("CBSE", "ICSE", "State Board")) board else "CBSE"
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf("gradeClass" to grade.coerceIn(6, 12), "board" to validBoard)
            ).onSuccess {
                _snackbarEvents.tryEmit("Updated profile to Class $grade • $validBoard")
            }.onFailure {
                _snackbarEvents.tryEmit("Failed to save profile: ${friendlyError(it)}")
            }
        }
    }

    fun updateUserRole(role: UserRole) {
        // Keep studio role switching strictly client-side so Firestore RBAC remains authoritative.
        _previewRoleOverride.value = role
        _snackbarEvents.tryEmit("Viewing workspace as ${role.label} (Server rules enforce permissions)")
    }

    fun updateDailyGoal(minutes: Int) {
        viewModelScope.launch {
            val clamped = minutes.coerceIn(30, 360)
            repository.updateProfileFields(mapOf("dailyGoalMinutes" to clamped))
                .onSuccess { _snackbarEvents.tryEmit("Daily study goal set to $clamped mins") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun toggleScheduleItem(index: Int) {
        val list = _scheduleItems.value.toMutableList()
        if (index in list.indices) {
            val toggled = list[index].copy(isCompleted = !list[index].isCompleted)
            list[index] = toggled
            _scheduleItems.value = list
            if (toggled.isCompleted) {
                awardXp(25, studyMinutesDelta = 15)
            }
        }
    }

    fun awardXp(xp: Int, studyMinutesDelta: Int = 5) {
        viewModelScope.launch {
            repository.incrementXpAndMinutes(xpDelta = xp, studyMinutesDelta = studyMinutesDelta)
        }
    }

    fun claimWeeklyReward() {
        if (weeklyRewardClaimed.value) return
        viewModelScope.launch {
            repository.claimWeeklyReward(xpBonus = 250)
                .onSuccess {
                    _snackbarEvents.tryEmit("Claimed +250 XP Weekly Challenge Bonus!")
                }.onFailure {
                    _snackbarEvents.tryEmit(friendlyError(it))
                }
        }
    }

    fun loadMoreQuestions() {
        val cursor = lastQuestionSnapshot ?: return
        if (_isLoadingMoreQuestions.value || !_hasMoreQuestions.value) return
        _isLoadingMoreQuestions.value = true
        viewModelScope.launch {
            repository.fetchMoreQuestions(cursor)
                .onSuccess { page ->
                    _extraQuestions.update { it + page.items }
                    lastQuestionSnapshot = page.lastSnapshot ?: lastQuestionSnapshot
                    _hasMoreQuestions.value = page.hasMore
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
            _isLoadingMoreQuestions.value = false
        }
    }

    fun loadMoreCommunityPosts() {
        val cursor = lastCommunitySnapshot ?: return
        if (_isLoadingMoreCommunity.value || !_hasMoreCommunityPosts.value) return
        _isLoadingMoreCommunity.value = true
        viewModelScope.launch {
            brandRepo.fetchMoreCommunityPosts(cursor)
                .onSuccess { page ->
                    _extraCommunityPosts.update { it + page.items }
                    lastCommunitySnapshot = page.lastSnapshot ?: lastCommunitySnapshot
                    _hasMoreCommunityPosts.value = page.hasMore
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
            _isLoadingMoreCommunity.value = false
        }
    }

    // Question Bank actions (user-scoped bookmarks & attempts)
    fun toggleBookmark(question: QuestionEntity) {
        if (question.docId.isBlank()) return
        val next = !question.isBookmarked
        viewModelScope.launch {
            repository.setBookmark(question.docId, next)
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun recordQuestionAttempt(question: QuestionEntity, isCorrect: Boolean) {
        if (question.docId.isBlank()) return
        viewModelScope.launch {
            repository.saveAttempt(
                questionDocId = question.docId,
                attemptedCount = question.attemptedCount + 1,
                correctCount = question.correctCount + if (isCorrect) 1 else 0,
                lastWrong = !isCorrect,
                awardXpDelta = if (isCorrect) 15 else 0,
                studyMinutesDelta = if (isCorrect) 2 else 0
            ).onSuccess {
                if (isCorrect) {
                    _snackbarEvents.tryEmit("Correct! +15 XP earned")
                } else {
                    _snackbarEvents.tryEmit("Saved to 'Practice Again' review list")
                }
            }.onFailure {
                _snackbarEvents.tryEmit(friendlyError(it))
            }
        }
    }

    // Sample papers / PYQs (user-scoped offline toggle flag)
    fun togglePaperDownload(paper: SamplePaperEntity) {
        if (paper.docId.isBlank()) return
        val next = !paper.isDownloaded
        viewModelScope.launch {
            repository.saveNotePref(paper.docId, bookmarked = false, downloaded = next)
                .onSuccess {
                    val msg = if (next) "Saved '${paper.title}' for offline use" else "Removed offline copy"
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    // Smart Exam Timer
    fun startExam(title: String, subjectFilter: String, durationMinutes: Int, navigate: Boolean = true) {
        val pool = questions.value.filter { q ->
            subjectFilter == "All" ||
                (subjectFilter == "Science" && q.subject in listOf("Physics", "Chemistry", "Biology")) ||
                q.subject.equals(subjectFilter, ignoreCase = true)
        }.ifEmpty { questions.value }

        examTimerJob?.cancel()
        _activeExam.value = ActiveExamState(
            isActive = true,
            isSubmitted = false,
            title = title,
            subject = subjectFilter,
            durationMinutes = durationMinutes,
            remainingSeconds = (durationMinutes * 60).coerceAtLeast(60),
            currentIndex = 0,
            questions = pool,
            selectedAnswers = emptyMap(),
            markedForReview = emptySet(),
            lastResult = null
        )
        startTimerTicker()
        if (navigate) {
            navigateTo(AppDestination.ExamSimulator(title, subjectFilter, durationMinutes))
        }
    }

    private fun startTimerTicker() {
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (_activeExam.value.isActive && !_activeExam.value.isSubmitted) {
                delay(1000L)
                val current = _activeExam.value
                if (current.remainingSeconds <= 1) {
                    _activeExam.value = current.copy(remainingSeconds = 0)
                    submitExam(autoSubmitted = true)
                    break
                } else {
                    _activeExam.value = current.copy(remainingSeconds = current.remainingSeconds - 1)
                }
            }
        }
    }

    fun selectExamAnswer(questionId: Int, answer: String) {
        _activeExam.update { state ->
            state.copy(selectedAnswers = state.selectedAnswers + (questionId to answer))
        }
    }

    fun toggleMarkForReview(questionId: Int) {
        _activeExam.update { state ->
            val next = if (questionId in state.markedForReview) {
                state.markedForReview - questionId
            } else {
                state.markedForReview + questionId
            }
            state.copy(markedForReview = next)
        }
    }

    fun jumpToExamQuestion(index: Int) {
        _activeExam.update { state ->
            val clamped = index.coerceIn(0, (state.questions.size - 1).coerceAtLeast(0))
            state.copy(currentIndex = clamped)
        }
    }

    fun submitExam(autoSubmitted: Boolean = false) {
        examTimerJob?.cancel()
        val state = _activeExam.value
        if (state.isSubmitted || state.questions.isEmpty()) return

        var correct = 0
        var wrong = 0
        state.questions.forEach { q ->
            val picked = state.selectedAnswers[q.id]
            if (picked != null && picked.isNotBlank()) {
                val isMatch = picked.trim().equals(q.correctAnswer.trim(), ignoreCase = true) ||
                    (q.correctAnswer.contains("|") && picked.split("|").toSet() == q.correctAnswer.split("|").toSet()) ||
                    (q.optionsCsv.isBlank() && picked.length >= 6)
                if (isMatch) correct++ else wrong++
            }
        }
        val attempted = state.selectedAnswers.size
        val scorePercent = ((correct.toFloat() / state.questions.size) * 100).toInt()
        val timeTaken = (state.durationMinutes * 60 - state.remainingSeconds).coerceAtLeast(1)

        val attempt = ExamAttemptEntity(
            paperTitle = state.title,
            subject = state.subject,
            totalQuestions = state.questions.size,
            attempted = attempted,
            correct = correct,
            wrong = wrong,
            markedForReview = state.markedForReview.size,
            scorePercent = scorePercent,
            timeTakenSeconds = timeTaken,
            mode = if (autoSubmitted) "Auto-Submitted" else "Smart Timer"
        )

        _activeExam.value = state.copy(
            isActive = false,
            isSubmitted = true,
            lastResult = attempt
        )

        viewModelScope.launch {
            repository.recordTestResult(
                attempt = attempt,
                xpDelta = 50 + (correct * 10),
                studyMinutesDelta = (timeTaken / 60).coerceAtLeast(5)
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (autoSubmitted) "Time ended — Exam saved to Cloud!" else "Exam saved! Scored $scorePercent%"
                )
            }.onFailure {
                _snackbarEvents.tryEmit("Could not save test result: ${friendlyError(it)}")
            }
        }
    }

    fun resetExamState() {
        examTimerJob?.cancel()
        _activeExam.value = ActiveExamState()
    }

    // Live Classroom (user-scoped attendance/reminders/notes + shared messages)
    fun toggleReminder(liveClass: LiveClassEntity) {
        if (liveClass.docId.isBlank()) return
        val next = !liveClass.isReminderSet
        viewModelScope.launch {
            repository.saveClassState(
                classDocId = liveClass.docId,
                attended = liveClass.isAttended,
                reminderSet = next,
                notesDownloaded = liveClass.isNotesDownloaded
            ).onSuccess {
                _snackbarEvents.tryEmit(if (next) "Reminder enabled for ${liveClass.title}" else "Reminder removed")
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun markClassAttended(liveClass: LiveClassEntity) {
        if (liveClass.docId.isBlank() || liveClass.isAttended) return
        viewModelScope.launch {
            repository.saveClassState(
                classDocId = liveClass.docId,
                attended = true,
                reminderSet = liveClass.isReminderSet,
                notesDownloaded = liveClass.isNotesDownloaded,
                incrementAttendee = true,
                xpDelta = 30,
                studyMinutesDelta = 10
            ).onSuccess {
                _snackbarEvents.tryEmit("Attendance marked • +30 XP")
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun toggleClassNotesDownload(liveClass: LiveClassEntity) {
        if (liveClass.docId.isBlank()) return
        val next = !liveClass.isNotesDownloaded
        viewModelScope.launch {
            repository.saveClassState(
                classDocId = liveClass.docId,
                attended = liveClass.isAttended,
                reminderSet = liveClass.isReminderSet,
                notesDownloaded = next
            ).onSuccess {
                _snackbarEvents.tryEmit(if (next) "Class notes saved" else "Removed offline notes")
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun sendClassChat(classId: Int, text: String, isDoubt: Boolean) {
        if (text.isBlank()) return
        val classDocId = liveClasses.value.firstOrNull { it.id == classId }?.docId
            ?: liveClasses.value.firstOrNull { it.status == "LIVE" }?.docId
            ?: liveClasses.value.firstOrNull()?.docId
            ?: run {
                _snackbarEvents.tryEmit("No active class found yet.")
                return
            }
        val p = profile.value
        val verifiedSenderRole = if (isAdminOrTeacher.value) p.roleName else UserRole.STUDENT.name
        viewModelScope.launch {
            repository.postClassMessage(
                classDocId = classDocId,
                senderName = p.name,
                senderRole = verifiedSenderRole,
                text = text.trim(),
                isDoubt = isDoubt
            ).onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun answerStudentDoubt(doubt: ClassChatMessageEntity, answer: String) {
        if (answer.isBlank() || doubt.classDocId.isBlank() || doubt.docId.isBlank()) return
        viewModelScope.launch {
            repository.answerClassDoubt(doubt.classDocId, doubt.docId, answer.trim())
                .onSuccess { _snackbarEvents.tryEmit("Reply sent to ${doubt.senderName}") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun votePoll(optionId: String) {
        _livePoll.update { poll ->
            if (poll.selectedOptionId != null) poll
            else poll.copy(
                selectedOptionId = optionId,
                options = poll.options.map { opt ->
                    if (opt.id == optionId) opt.copy(votes = opt.votes + 1) else opt
                }
            )
        }
    }

    fun toggleScreenSharing() {
        _isScreenSharing.update { !it }
    }

    fun toggleHandRaise() {
        _handRaised.update { !it }
    }

    // Video lectures & Notes
    fun updateVideoProgress(lecture: VideoLectureEntity, percent: Int) {
        if (lecture.docId.isBlank()) return
        val clamped = percent.coerceIn(0, 100)
        viewModelScope.launch {
            repository.saveVideoProgress(lecture.docId, clamped, lecture.isNotesDownloaded)
                .onSuccess {
                    if (clamped == 100 && lecture.progressPercent < 100) {
                        awardXp(40, studyMinutesDelta = 12)
                        _snackbarEvents.tryEmit("Lecture completed! +40 XP")
                    }
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun toggleVideoNotesDownload(lecture: VideoLectureEntity) {
        if (lecture.docId.isBlank()) return
        viewModelScope.launch {
            repository.saveVideoProgress(lecture.docId, lecture.progressPercent, !lecture.isNotesDownloaded)
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun toggleNoteBookmark(note: StudyNoteEntity) {
        if (note.docId.isBlank()) return
        viewModelScope.launch {
            repository.saveNotePref(note.docId, bookmarked = !note.isBookmarked, downloaded = note.isDownloaded)
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun toggleNoteDownload(note: StudyNoteEntity) {
        if (note.docId.isBlank()) return
        val next = !note.isDownloaded
        viewModelScope.launch {
            repository.saveNotePref(note.docId, bookmarked = note.isBookmarked, downloaded = next)
                .onSuccess {
                    _snackbarEvents.tryEmit(if (next) "PDF saved offline" else "Offline PDF removed")
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    // Live Gemini AI Doubt Solver via Firebase AI Logic + App Check
    fun askAiTutor(questionText: String, imageUri: String? = null) {
        askAiTutorWithContext(questionText, imageUri, subject = "All", chapter = "", mode = "STEP_BY_STEP")
    }

    fun askAiTutorWithContext(
        questionText: String,
        imageUri: String? = null,
        subject: String = "All",
        chapter: String = "",
        mode: String = "STEP_BY_STEP"
    ) {
        val clean = questionText.trim()
        if (clean.isEmpty() && imageUri == null) return
        val displayText = if (clean.isEmpty()) "Analyze this attached question image" else clean
        val lang = aiLanguage.value
        val p = profile.value

        val streamMsgId = System.nanoTime() + 1L
        _aiMessages.update {
            it + AiMessage(isUser = true, text = displayText, language = lang, imageUri = imageUri) +
                AiMessage(id = streamMsgId, isUser = false, text = "", language = lang)
        }
        _isAiThinking.value = true

        viewModelScope.launch {
            val result = repository.aiRepository.askTutorStream(
                prompt = displayText,
                language = lang,
                imageUri = imageUri,
                gradeClass = p.gradeClass,
                board = p.board,
                subject = subject,
                chapter = chapter,
                mode = mode,
                onPartialText = { partial ->
                    _aiMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == streamMsgId) msg.copy(text = partial) else msg
                        }
                    }
                }
            )
            result.onSuccess { reply ->
                _aiMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == streamMsgId) {
                            msg.copy(
                                text = reply.text,
                                isPlaceholderResponse = false,
                                isError = false,
                                followUpPrompts = reply.followUpPrompts
                            )
                        } else msg
                    }
                }
                awardXp(10, studyMinutesDelta = 2)
            }.onFailure { err ->
                _aiMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == streamMsgId) {
                            msg.copy(
                                text = err.localizedMessage ?: "Unable to reach Gemini AI right now. Please try again.",
                                isPlaceholderResponse = false,
                                isError = true
                            )
                        } else msg
                    }
                }
            }
            _isAiThinking.value = false
        }
    }

    // Admin & Teacher CRUD (Enforced by Firestore security rules)
    fun uploadQuestion(question: QuestionEntity) {
        viewModelScope.launch {
            repository.addQuestion(question)
                .onSuccess { _snackbarEvents.tryEmit("Published ${question.questionType} to Firestore Question Bank") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun deleteQuestion(question: QuestionEntity) {
        if (question.docId.isBlank()) return
        viewModelScope.launch {
            repository.deleteQuestion(question.docId)
                .onSuccess { _snackbarEvents.tryEmit("Question deleted") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun uploadSamplePaper(paper: SamplePaperEntity) {
        viewModelScope.launch {
            repository.addSamplePaper(paper)
                .onSuccess { _snackbarEvents.tryEmit("Uploaded '${paper.title}' to Firestore") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun scheduleLiveClass(liveClass: LiveClassEntity) {
        viewModelScope.launch {
            repository.addLiveClass(liveClass)
                .onSuccess { _snackbarEvents.tryEmit("Scheduled '${liveClass.title}'") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun uploadNote(note: StudyNoteEntity) {
        viewModelScope.launch {
            repository.addStudyNote(note)
                .onSuccess { _snackbarEvents.tryEmit("Added '${note.title}' to Cloud Library") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun addManagedUser(user: ManagedUserEntity) {
        viewModelScope.launch {
            repository.addManagedUser(user)
                .onSuccess { _snackbarEvents.tryEmit("Added ${user.role.lowercase()} ${user.name}") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun deleteManagedUser(user: ManagedUserEntity) {
        if (user.docId.isBlank()) return
        viewModelScope.launch {
            repository.deleteManagedUser(user.docId)
                .onSuccess { _snackbarEvents.tryEmit("Removed ${user.name}") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun seedCatalogToFirestore() {
        if (_isSeeding.value) return
        _isSeeding.value = true
        viewModelScope.launch {
            repository.seedInitialCatalogToFirestore()
                .onSuccess { count ->
                    _snackbarEvents.tryEmit("Seeded $count curriculum items to Firestore!")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit("Seed failed: ${friendlyError(err)}")
                }
            _isSeeding.value = false
        }
    }

    // Derived analytics & gamification
    fun computeSubjectPerformance(allQuestions: List<QuestionEntity>): List<SubjectPerformance> {
        return allQuestions.groupBy { it.subject }.map { (subject, items) ->
            val attempted = items.sumOf { it.attemptedCount }.coerceAtLeast(1)
            val correct = items.sumOf { it.correctCount }
            val hasAttempts = items.any { it.attemptedCount > 0 }
            val accuracy = if (hasAttempts) ((correct.toFloat() / attempted) * 100).toInt().coerceIn(0, 100) else 0
            SubjectPerformance(subject, accuracy, if (hasAttempts) attempted else 0, correct)
        }.sortedByDescending { it.accuracy }
    }

    fun computeChapterAccuracy(allQuestions: List<QuestionEntity>): List<ChapterAccuracy> {
        return allQuestions.groupBy { it.chapter }.map { (chapter, items) ->
            val attempted = items.sumOf { it.attemptedCount }
            val correct = items.sumOf { it.correctCount }
            val acc = if (attempted > 0) ((correct.toFloat() / attempted) * 100).toInt().coerceIn(0, 100) else 50
            ChapterAccuracy(chapter, items.firstOrNull()?.subject ?: "General", acc, attempted)
        }.sortedBy { it.accuracy }
    }

    // Quick custom test launcher for Smart Revision
    fun startCustomRevisionExam(title: String, pool: List<QuestionEntity>) {
        if (pool.isEmpty()) {
            _snackbarEvents.tryEmit("No questions available for this revision set yet.")
            return
        }
        val duration = (pool.size * 2).coerceIn(10, 60)
        examTimerJob?.cancel()
        _activeExam.value = ActiveExamState(
            isActive = true,
            isSubmitted = false,
            title = title,
            subject = "Revision",
            durationMinutes = duration,
            remainingSeconds = duration * 60,
            currentIndex = 0,
            questions = pool,
            selectedAnswers = emptyMap(),
            markedForReview = emptySet(),
            lastResult = null
        )
        startTimerTicker()
        navigateTo(AppDestination.ExamSimulator(title, "Revision", duration))
    }

    // Founder Corner, Announcements, Community & Daily Quiz Mutations
    fun saveFounderProfile(founder: FounderProfileUi) {
        viewModelScope.launch {
            brandRepo.saveFounderProfile(founder)
                .onSuccess { _snackbarEvents.tryEmit("Saved ${founder.instagramHandle} profile!") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun addAnnouncement(title: String, body: String, category: String) {
        viewModelScope.launch {
            brandRepo.addAnnouncement(title, body, category, profile.value.name)
                .onSuccess { _snackbarEvents.tryEmit("Official update published!") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun createCommunityPost(category: String, subject: String, chapter: String, title: String, body: String) {
        createCommunityPostWithResource(category, subject, chapter, title, body, null)
    }

    fun createCommunityPostWithResource(
        category: String,
        subject: String,
        chapter: String,
        title: String,
        body: String,
        resourceUrl: String?
    ) {
        val p = profile.value
        val verifiedRole = if (isAdminOrTeacher.value) p.roleName else UserRole.STUDENT.name
        viewModelScope.launch {
            brandRepo.createCommunityPost(
                authorName = p.name,
                authorRole = verifiedRole,
                category = category,
                subject = subject,
                chapter = chapter,
                title = title,
                body = body,
                resourceUrl = resourceUrl,
                xpDelta = 10,
                studyMinutesDelta = 2
            ).onSuccess {
                _snackbarEvents.tryEmit("Posted to Student Community (+10 XP)")
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun loadRepliesForPost(postId: String) {
        if (postId.isBlank() || replyJobs.containsKey(postId)) return
        replyJobs[postId] = viewModelScope.launch {
            brandRepo.observePostReplies(currentUserId, postId)
                .safeRecover(emptyList(), "post replies")
                .collect { replies ->
                    _repliesByPost.update { it + (postId to replies) }
                }
        }
    }

    fun addReplyToPost(postId: String, body: String, resourceUrl: String?) {
        if (postId.isBlank() || body.isBlank()) return
        val p = profile.value
        val verifiedRole = if (isAdminOrTeacher.value) p.roleName else UserRole.STUDENT.name
        viewModelScope.launch {
            brandRepo.addPostReply(
                postId = postId,
                authorName = p.name,
                authorRole = verifiedRole,
                body = body,
                resourceUrl = resourceUrl
            ).onSuccess {
                _snackbarEvents.tryEmit("Answer posted!")
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    // --- Focus Room, AI Study Planner, Career Navigator & National Leaderboard ---
    fun recordFocusSession(label: String, subject: String, minutes: Int, sessionType: String) {
        val isBreak = sessionType.endsWith("BREAK")
        val xp = if (isBreak) 0 else (minutes / 5).coerceIn(5, 60)
        viewModelScope.launch {
            advancedRepo.recordFocusSession(
                label = label,
                subject = subject,
                durationMinutes = minutes,
                sessionType = sessionType,
                xpDelta = xp
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (isBreak) "Break logged. Ready for the next study block!"
                    else "Focus session saved! +$xp XP & $minutes mins logged."
                )
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun generateStudyPlan(
        grade: Int,
        subjects: List<String>,
        examDateKey: String,
        dailyHours: Double,
        useAi: Boolean
    ) {
        if (subjects.isEmpty()) {
            _snackbarEvents.tryEmit("Select at least one subject first.")
            return
        }
        _isGeneratingPlan.value = true
        viewModelScope.launch {
            val weakTopics = computeChapterAccuracy(questions.value)
                .filter { it.attempts > 0 && it.accuracy < 70 }
                .take(4)
                .map { "${it.subject}: ${it.chapter}" }
            val result = if (useAi) {
                repository.aiRepository.generateStudyPlan(
                    gradeClass = grade,
                    board = profile.value.board,
                    subjects = subjects,
                    examDateKey = examDateKey,
                    dailyHours = dailyHours,
                    weakTopics = weakTopics
                )
            } else {
                Result.success(
                    StudyPlannerEngine.generateLocalSchedule(
                        gradeClass = grade,
                        subjects = subjects,
                        examDateKey = examDateKey,
                        dailyHours = dailyHours,
                        weakTopics = weakTopics
                    )
                )
            }
            result.onSuccess { generated ->
                advancedRepo.saveStudyPlan(generated)
                    .onSuccess {
                        _snackbarEvents.tryEmit(
                            if (generated.generatedByAi) "AI Study Timetable saved!" else "Smart Timetable generated & saved!"
                        )
                    }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
            }.onFailure { err ->
                // Transparent fallback notice if AI call is unavailable
                val fallback = StudyPlannerEngine.generateLocalSchedule(
                    gradeClass = grade,
                    subjects = subjects,
                    examDateKey = examDateKey,
                    dailyHours = dailyHours,
                    weakTopics = weakTopics
                )
                advancedRepo.saveStudyPlan(fallback)
                _snackbarEvents.tryEmit("AI unavailable (${err.localizedMessage ?: "retry later"}) — saved Smart Timetable instead.")
            }
            _isGeneratingPlan.value = false
        }
    }

    fun toggleStudyPlanItem(itemId: String) {
        val current = studyPlan.value ?: return
        val updatedItems = current.items.map { item ->
            if (item.id == itemId) item.copy(completed = !item.completed) else item
        }
        val toggledToDone = updatedItems.firstOrNull { it.id == itemId }?.completed == true
        viewModelScope.launch {
            advancedRepo.saveStudyPlan(current.copy(items = updatedItems))
                .onSuccess {
                    if (toggledToDone) awardXp(15, studyMinutesDelta = 5)
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun autoAdjustStudyPlan() {
        val current = studyPlan.value ?: return
        val adjusted = StudyPlannerEngine.autoAdjustSchedule(current)
        viewModelScope.launch {
            advancedRepo.saveStudyPlan(adjusted)
                .onSuccess { _snackbarEvents.tryEmit("Pending topics auto-adjusted into upcoming days!") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun saveCareerProfile(career: FirestoreCareerProfile) {
        viewModelScope.launch {
            advancedRepo.saveCareerProfile(career)
                .onSuccess { _snackbarEvents.tryEmit("Career preferences saved!") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
        _leaderboardPeriod.value = period
    }

    fun toggleHidePublicProfile(hide: Boolean) {
        syncLeaderboardSnapshot(hideOverride = hide)
    }

    fun syncLeaderboardSnapshot(hideOverride: Boolean? = null) {
        val p = profile.value
        val hide = hideOverride ?: p.hidePublicProfile
        val bestDailyQuiz = dailyQuizEntries.value.firstOrNull { it.userId == currentUserId }?.scorePercent ?: 0
        val unlockedBadges = computeBadges(p, examAttempts.value).count { it.unlocked }
        viewModelScope.launch {
            advancedRepo.syncLeaderboardProfile(
                displayName = p.name,
                gradeLabel = "Class ${p.gradeClass} • ${p.board}",
                xpPoints = p.xpPoints,
                weeklyXp = (p.xpPoints / 2).coerceAtLeast(0),
                monthlyXp = p.xpPoints,
                quizBestPercent = bestDailyQuiz,
                streakDays = p.streakDays,
                badgeCount = unlockedBadges,
                hidePublicProfile = hide
            ).onSuccess {
                if (hideOverride != null) {
                    _snackbarEvents.tryEmit(
                        if (hide) "Public leaderboard profile hidden for privacy."
                        else "Public profile enabled on National Leaderboard."
                    )
                }
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            brandRepo.deleteCommunityPost(postId)
                .onSuccess { _snackbarEvents.tryEmit("Post deleted") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun reportCommunityPost(postId: String, postTitle: String, reason: String) {
        viewModelScope.launch {
            brandRepo.reportCommunityPost(postId, postTitle, reason)
                .onSuccess { _snackbarEvents.tryEmit("Report sent to moderators for review") }
                .onFailure { _snackbarEvents.tryEmit("Already reported or unable to submit: ${friendlyError(it)}") }
        }
    }

    fun resolveCommunityReport(reportId: String) {
        viewModelScope.launch {
            brandRepo.resolveCommunityReport(reportId)
                .onSuccess { _snackbarEvents.tryEmit("Report dismissed") }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun deleteReportedPost(postId: String, reportId: String) {
        viewModelScope.launch {
            brandRepo.removeReportedPostAtomic(postId, reportId)
                .onSuccess {
                    _snackbarEvents.tryEmit("Reported post removed & resolved")
                }
                .onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun submitDailyQuizResult(score: Int, total: Int, timeTakenSeconds: Int) {
        val alreadySubmitted = dailyQuizEntries.value.any { it.userId == currentUserId }
        if (alreadySubmitted) {
            _snackbarEvents.tryEmit("Practice complete! Today's official leaderboard score is already locked.")
            return
        }
        val p = profile.value
        val xpEarned = 50 + (score * 5)
        viewModelScope.launch {
            brandRepo.submitDailyQuizEntry(
                dateKey = todayDateKey,
                displayName = p.name,
                score = score,
                totalQuestions = total,
                timeTakenSeconds = timeTakenSeconds,
                xpDelta = xpEarned,
                studyMinutesDelta = (timeTakenSeconds / 60).coerceAtLeast(3)
            ).onSuccess {
                _snackbarEvents.tryEmit("Daily Quiz saved! +$xpEarned XP earned")
            }.onFailure { _snackbarEvents.tryEmit(friendlyError(it)) }
        }
    }

    fun computeBadges(p: StudentProfileEntity, attempts: List<ExamAttemptEntity>): List<AchievementBadge> {
        val bestDailyQuiz = dailyQuizEntries.value.firstOrNull { it.userId == currentUserId }?.scorePercent ?: 0
        return listOf(
            AchievementBadge("First Test Completed", "Complete at least 1 mock test", attempts.isNotEmpty(), "timer"),
            AchievementBadge("7-Day Learning Streak", "Maintain a 7+ day study streak", p.streakDays >= 7, "flame"),
            AchievementBadge("Chapter Master", "Complete 10+ chapters", p.completedChapters >= 10, "book"),
            AchievementBadge("Perfect Score", "Score 100% in any mock test", attempts.any { it.scorePercent == 100 }, "trophy"),
            AchievementBadge("Quiz Champion", "Score 80%+ in Daily Quiz", bestDailyQuiz >= 80, "bolt"),
            AchievementBadge("Consistent Learner", "Earn 500+ XP or 3+ day streak", p.xpPoints >= 500 || p.streakDays >= 3, "star")
        )
    }

    fun computeLeaderboard(p: StudentProfileEntity): List<LeaderboardEntry> {
        val entries = dailyQuizEntries.value
        if (entries.isEmpty()) {
            return listOf(
                LeaderboardEntry(1, p.name, "Class ${p.gradeClass} • ${p.board}", p.xpPoints, p.streakDays, isCurrentUser = true)
            )
        }
        return entries.mapIndexed { idx, e ->
            LeaderboardEntry(
                rank = idx + 1,
                name = e.displayName,
                gradeLabel = "Daily Quiz ${e.score}/${e.totalQuestions}",
                xpPoints = e.scorePercent,
                streakDays = e.timeTakenSeconds,
                isCurrentUser = e.userId == currentUserId
            )
        }
    }

    private fun FirestoreTestResult.toEntity() = ExamAttemptEntity(
        id = id.hashCode(),
        docId = id,
        paperTitle = paperTitle,
        subject = subject,
        totalQuestions = totalQuestions,
        attempted = attempted,
        correct = correct,
        wrong = wrong,
        markedForReview = markedForReview,
        scorePercent = scorePercent,
        timeTakenSeconds = timeTakenSeconds,
        timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        mode = mode
    )

    private fun FirestoreClassMessage.toEntity(activeClassDocId: String) = ClassChatMessageEntity(
        id = id.hashCode(),
        docId = id,
        classId = activeClassDocId.hashCode(),
        classDocId = classId.ifBlank { activeClassDocId },
        senderName = senderName,
        senderRole = senderRole,
        message = message,
        isDoubt = doubt,
        isAnswered = answered,
        answerText = answerText,
        timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )

    private fun FirestoreManagedUser.toEntity() = ManagedUserEntity(
        id = id.hashCode(),
        docId = id,
        name = name,
        role = role,
        gradeOrDept = gradeOrDept,
        board = board,
        accuracyPercent = accuracyPercent,
        xpPoints = xpPoints,
        status = status
    )
}
