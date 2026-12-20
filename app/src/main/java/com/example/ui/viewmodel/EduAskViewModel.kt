package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.eduask.EduAskActiveStreamState
import com.example.data.eduask.EduAskAiAdapter
import com.example.data.eduask.EduAskArtifactUi
import com.example.data.eduask.EduAskCitationUi
import com.example.data.eduask.EduAskDifficulty
import com.example.data.eduask.EduAskErrorCode
import com.example.data.eduask.EduAskLogger
import com.example.data.eduask.EduAskMessageStatus
import com.example.data.eduask.EduAskMessageUi
import com.example.data.eduask.EduAskMode
import com.example.data.eduask.EduAskRepository
import com.example.data.eduask.EduAskRetriever
import com.example.data.eduask.EduAskRole
import com.example.data.eduask.EduAskStreamEvent
import com.example.data.eduask.EduAskStreamRequest
import com.example.data.eduask.EduAskThreadUi
import com.example.data.eduask.EduAskToolCallUi
import com.example.data.eduask.EduAskTreeEngine
import com.example.data.eduask.EduAskUsageUi
import com.example.data.eduask.EduAskValidator
import com.example.data.eduask.FirebaseEduAskAiAdapter
import com.example.data.eduask.IdempotencyGuard
import com.example.data.eduask.PreviewEduAskAiAdapter
import com.example.data.eduask.SlidingWindowRateLimiter
import com.example.data.eduask.StreamPhase
import com.example.data.model.QuestionEntity
import com.example.data.model.StudyNoteEntity
import com.example.ui.screens.EduAskUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Shared ViewModel powering EduAsk inside EduLift Verse.
 * Supports both authenticated Cloud Firestore + Firebase AI Logic streaming AND
 * local-only Pre-Publish Preview Mode (zero unauthenticated Firestore reads/writes).
 */
class EduAskViewModel(
    application: Application,
    private val uid: String?
) : AndroidViewModel(application) {

    private val isLive = !uid.isNullOrBlank()
    private val repository: EduAskRepository? = if (isLive) EduAskRepository(application) else null
    private val aiAdapter: EduAskAiAdapter =
        if (isLive) FirebaseEduAskAiAdapter(application.applicationContext) else PreviewEduAskAiAdapter()

    private val rateLimiter = SlidingWindowRateLimiter(maxRequests = 20, windowMs = 60_000L)
    private val idempotencyGuard = IdempotencyGuard(ttlMs = 8_000L)

    private val _uiState = MutableStateFlow(EduAskUiState(isLiveAiEnabled = aiAdapter.isLiveAiEnabled))
    val uiState: StateFlow<EduAskUiState> = _uiState.asStateFlow()

    private var notesCorpus: List<StudyNoteEntity> = emptyList()
    private var questionsCorpus: List<QuestionEntity> = emptyList()
    private var studentGradeClass: Int = 10
    private var studentBoard: String = "CBSE"

    // In-memory store per thread for Preview Mode & optimistic UI reconciliation
    private val localMessagesByThread = HashMap<String, List<EduAskMessageUi>>()
    private val localArtifactsByThread = HashMap<String, List<EduAskArtifactUi>>()

    private var threadsObserverJob: Job? = null
    private var messagesObserverJob: Job? = null
    private var artifactsObserverJob: Job? = null
    private var activeStreamJob: Job? = null
    private var lastCheckpointRequest: EduAskStreamRequest? = null

    init {
        if (isLive && uid != null && repository != null) {
            threadsObserverJob = viewModelScope.launch {
                repository.observeThreads(uid).collect { remoteThreads ->
                    _uiState.update { cur ->
                        val activeId = cur.activeThreadId
                            ?.takeIf { id -> remoteThreads.any { it.id == id } }
                            ?: remoteThreads.firstOrNull()?.id
                        cur.copy(threads = remoteThreads, activeThreadId = activeId)
                    }
                    val target = _uiState.value.activeThreadId
                    if (target != null && messagesObserverJob == null) {
                        attachThreadObservers(target)
                    }
                }
            }
        }
    }

    fun updateLibraryCorpus(
        notes: List<StudyNoteEntity>,
        questions: List<QuestionEntity>,
        gradeClass: Int,
        board: String
    ) {
        notesCorpus = notes
        questionsCorpus = questions
        studentGradeClass = gradeClass
        studentBoard = board
    }

    private fun attachThreadObservers(threadId: String) {
        if (!isLive || uid == null || repository == null) {
            val msgs = localMessagesByThread[threadId].orEmpty()
            val arts = localArtifactsByThread[threadId].orEmpty()
            val leaf = _uiState.value.threads.firstOrNull { it.id == threadId }?.activeLeafMessageId
            _uiState.update {
                it.copy(
                    activeThreadId = threadId,
                    allMessages = msgs,
                    activePath = EduAskTreeEngine.resolveActivePath(msgs, leaf),
                    artifacts = arts
                )
            }
            return
        }

        messagesObserverJob?.cancel()
        artifactsObserverJob?.cancel()
        messagesObserverJob = viewModelScope.launch {
            repository.observeMessages(uid, threadId).collect { msgs ->
                _uiState.update { cur ->
                    if (cur.activeThreadId != threadId) return@update cur
                    val leaf = cur.threads.firstOrNull { it.id == threadId }?.activeLeafMessageId
                    cur.copy(
                        allMessages = msgs,
                        activePath = EduAskTreeEngine.resolveActivePath(msgs, leaf)
                    )
                }
            }
        }
        artifactsObserverJob = viewModelScope.launch {
            repository.observeArtifacts(uid, threadId).collect { arts ->
                _uiState.update { cur ->
                    if (cur.activeThreadId != threadId) return@update cur
                    cur.copy(artifacts = arts)
                }
            }
        }
    }

    fun selectThread(threadId: String) {
        if (_uiState.value.activeThreadId == threadId) return
        stopStreaming()
        _uiState.update { it.copy(activeThreadId = threadId, statusNotice = null) }
        attachThreadObservers(threadId)
    }

    fun startNewChat() {
        stopStreaming()
        messagesObserverJob?.cancel()
        messagesObserverJob = null
        artifactsObserverJob?.cancel()
        artifactsObserverJob = null
        lastCheckpointRequest = null
        _uiState.update {
            it.copy(
                activeThreadId = null,
                allMessages = emptyList(),
                activePath = emptyList(),
                artifacts = emptyList(),
                streamState = EduAskActiveStreamState(),
                statusNotice = null
            )
        }
    }

    fun setLanguage(language: String) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun setMode(mode: EduAskMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                hintsOnlyLock = if (mode == EduAskMode.SOCRATIC) true else it.hintsOnlyLock
            )
        }
    }

    fun setDifficulty(difficulty: EduAskDifficulty) {
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun setSubject(subject: String) {
        _uiState.update { it.copy(selectedSubject = subject) }
    }

    fun setChapter(chapter: String) {
        _uiState.update { it.copy(chapterFocus = chapter) }
    }

    fun toggleHintsOnlyLock() {
        _uiState.update { it.copy(hintsOnlyLock = !it.hintsOnlyLock) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun renameThread(threadId: String, newTitle: String) {
        val clean = EduAskValidator.sanitizeTitle(newTitle)
        val prevThreads = _uiState.value.threads
        _uiState.update { cur ->
            cur.copy(threads = cur.threads.map { if (it.id == threadId) it.copy(title = clean) else it })
        }
        if (isLive && repository != null) {
            viewModelScope.launch {
                repository.renameThread(threadId, clean).onFailure { err ->
                    _uiState.update {
                        it.copy(threads = prevThreads, statusNotice = "Could not rename thread: ${err.localizedMessage}")
                    }
                }
            }
        }
    }

    fun togglePinThread(threadId: String, pinned: Boolean) {
        val prevThreads = _uiState.value.threads
        _uiState.update { cur ->
            cur.copy(threads = cur.threads.map { if (it.id == threadId) it.copy(pinned = pinned) else it })
        }
        if (isLive && repository != null) {
            viewModelScope.launch {
                repository.togglePinThread(threadId, pinned).onFailure { err ->
                    _uiState.update {
                        it.copy(threads = prevThreads, statusNotice = "Could not update pin: ${err.localizedMessage}")
                    }
                }
            }
        }
    }

    fun deleteThread(threadId: String) {
        val prevThreads = _uiState.value.threads
        val remaining = prevThreads.filterNot { it.id == threadId }
        val wasActive = _uiState.value.activeThreadId == threadId
        _uiState.update { cur ->
            cur.copy(
                threads = remaining,
                activeThreadId = if (wasActive) remaining.firstOrNull()?.id else cur.activeThreadId
            )
        }
        if (wasActive) {
            val nextId = remaining.firstOrNull()?.id
            if (nextId != null) attachThreadObservers(nextId) else startNewChat()
        }
        if (isLive && repository != null) {
            viewModelScope.launch {
                repository.deleteThread(threadId).onFailure { err ->
                    _uiState.update {
                        it.copy(threads = prevThreads, statusNotice = "Could not delete thread: ${err.localizedMessage}")
                    }
                }
            }
        } else {
            localMessagesByThread.remove(threadId)
            localArtifactsByThread.remove(threadId)
        }
    }

    fun sendPrompt(rawPrompt: String, imageUri: String?) {
        val state = _uiState.value
        when (val check = EduAskValidator.validatePrompt(rawPrompt, imageUri != null)) {
            is EduAskValidator.ValidationResult.Invalid -> {
                _uiState.update { it.copy(statusNotice = check.message) }
                return
            }
            EduAskValidator.ValidationResult.Valid -> Unit
        }
        val userKey = uid ?: "preview_local"
        if (!rateLimiter.allow(userKey)) {
            val sec = (rateLimiter.retryAfterMs(userKey) / 1000L).coerceAtLeast(1L)
            _uiState.update { it.copy(statusNotice = "Rate limit reached. Please wait ${sec}s before sending again.") }
            return
        }
        val idempKey = "${state.activeThreadId ?: "new"}|${rawPrompt.trim()}|${imageUri.orEmpty()}"
        if (!idempotencyGuard.tryAcquire(idempKey)) return

        val prompt = rawPrompt.trim().ifBlank { "Analyze the attached question image carefully." }
        val currentThreadId = state.activeThreadId
        val parentMsgId = state.activePath.lastOrNull()?.id
        val userBranchIdx = EduAskTreeEngine.nextBranchIndex(state.allMessages, parentMsgId)

        executeNewTurn(
            existingThreadId = currentThreadId,
            parentMessageId = parentMsgId,
            userBranchIndex = userBranchIdx,
            prompt = prompt,
            imageUri = imageUri
        )
    }

    fun editAndBranch(targetUserMessage: EduAskMessageUi, editedPrompt: String) {
        val state = _uiState.value
        val threadId = state.activeThreadId ?: return
        val clean = editedPrompt.trim()
        if (clean.isBlank()) return
        stopStreaming()
        val siblingBranchIdx = EduAskTreeEngine.nextBranchIndex(state.allMessages, targetUserMessage.parentMessageId)
        executeNewTurn(
            existingThreadId = threadId,
            parentMessageId = targetUserMessage.parentMessageId,
            userBranchIndex = siblingBranchIdx,
            prompt = clean,
            imageUri = targetUserMessage.imageUri
        )
    }

    fun regenerateAssistant(assistantMessage: EduAskMessageUi) {
        val state = _uiState.value
        val threadId = state.activeThreadId ?: return
        val parentUserId = assistantMessage.parentMessageId ?: return
        val userMsg = state.allMessages.firstOrNull { it.id == parentUserId } ?: return
        stopStreaming()

        val nextBranch = EduAskTreeEngine.nextBranchIndex(state.allMessages, parentUserId)
        val history = EduAskTreeEngine.buildHistoryForTurn(state.allMessages, parentUserId)
        val citations = EduAskRetriever.retrieve(
            query = userMsg.content,
            subjectFilter = state.selectedSubject,
            chapterFilter = state.chapterFocus,
            notes = notesCorpus,
            questions = questionsCorpus
        )

        viewModelScope.launch {
            val newAssistantId = if (isLive && repository != null) {
                repository.createRegenerateBranch(
                    threadId = threadId,
                    parentUserMessageId = parentUserId,
                    branchIndex = nextBranch,
                    mode = state.selectedMode,
                    difficulty = state.selectedDifficulty,
                    language = state.selectedLanguage
                ).getOrElse { err ->
                    _uiState.update { it.copy(statusNotice = "Could not create branch: ${err.localizedMessage}") }
                    return@launch
                }
            } else {
                val id = "msg_a_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val placeholder = EduAskMessageUi(
                    id = id,
                    threadId = threadId,
                    parentMessageId = parentUserId,
                    branchIndex = nextBranch,
                    role = EduAskRole.ASSISTANT,
                    content = "",
                    status = EduAskMessageStatus.STREAMING,
                    modelId = if (isLive) "gemini-4-hydrogen" else "preview-rag-only",
                    mode = state.selectedMode,
                    difficulty = state.selectedDifficulty,
                    language = state.selectedLanguage
                )
                upsertLocalMessage(threadId, placeholder, updateLeaf = true)
                id
            }

            val req = EduAskStreamRequest(
                userId = uid ?: "preview_local",
                threadId = threadId,
                userMessageId = parentUserId,
                assistantMessageId = newAssistantId,
                branchIndex = nextBranch,
                prompt = userMsg.content,
                imageUri = userMsg.imageUri,
                language = state.selectedLanguage,
                gradeClass = studentGradeClass,
                board = studentBoard,
                subject = state.selectedSubject,
                chapter = state.chapterFocus,
                mode = state.selectedMode,
                difficulty = state.selectedDifficulty,
                hintsOnlyLock = state.hintsOnlyLock,
                history = history,
                citations = citations
            )
            launchStream(req, existingContentPrefix = "")
        }
    }

    fun continueMessage(assistantMessage: EduAskMessageUi) {
        val state = _uiState.value
        val threadId = state.activeThreadId ?: return
        val parentUserId = assistantMessage.parentMessageId ?: return
        stopStreaming()

        val history = EduAskTreeEngine.buildHistoryForTurn(state.allMessages, parentUserId)
        val req = EduAskStreamRequest(
            userId = uid ?: "preview_local",
            threadId = threadId,
            userMessageId = parentUserId,
            assistantMessageId = assistantMessage.id,
            branchIndex = assistantMessage.branchIndex,
            prompt = assistantMessage.content,
            language = state.selectedLanguage,
            gradeClass = studentGradeClass,
            board = studentBoard,
            subject = state.selectedSubject,
            chapter = state.chapterFocus,
            mode = assistantMessage.mode,
            difficulty = assistantMessage.difficulty,
            hintsOnlyLock = state.hintsOnlyLock,
            history = history,
            citations = assistantMessage.citations,
            continuationPrefix = assistantMessage.content
        )
        launchStream(req, existingContentPrefix = assistantMessage.content)
    }

    fun resumeCheckpoint() {
        val checkpoint = lastCheckpointRequest ?: return
        val currentPartial = _uiState.value.allMessages
            .firstOrNull { it.id == checkpoint.assistantMessageId }
            ?.content
            .orEmpty()
        val resumeReq = if (currentPartial.isNotBlank()) {
            checkpoint.copy(
                streamId = UUID.randomUUID().toString(),
                continuationPrefix = currentPartial
            )
        } else {
            checkpoint.copy(streamId = UUID.randomUUID().toString())
        }
        launchStream(resumeReq, existingContentPrefix = currentPartial)
    }

    fun switchBranch(selectedMessageId: String) {
        val state = _uiState.value
        val threadId = state.activeThreadId ?: return
        val bestLeaf = EduAskTreeEngine.findBestLeafForBranch(state.allMessages, selectedMessageId)
        _uiState.update { cur ->
            cur.copy(
                threads = cur.threads.map { if (it.id == threadId) it.copy(activeLeafMessageId = bestLeaf) else it },
                activePath = EduAskTreeEngine.resolveActivePath(cur.allMessages, bestLeaf)
            )
        }
        if (isLive && repository != null) {
            viewModelScope.launch {
                repository.updateActiveLeaf(threadId, bestLeaf)
            }
        }
    }

    fun stopStreaming() {
        activeStreamJob?.cancel()
        activeStreamJob = null
    }

    fun saveArtifactVersion(artifact: EduAskArtifactUi, newTitle: String, newContent: String) {
        val nextVersion = artifact.version + 1
        val updated = artifact.copy(
            title = newTitle.trim().ifBlank { artifact.title },
            version = nextVersion,
            content = EduAskValidator.sanitizeContent(newContent),
            updatedAtMillis = System.currentTimeMillis()
        )
        val threadId = artifact.threadId
        val prevArts = _uiState.value.artifacts
        val nextArts = listOf(updated) + prevArts.filterNot { it.id == updated.id }
        localArtifactsByThread[threadId] = nextArts
        _uiState.update { it.copy(artifacts = nextArts) }

        if (isLive && repository != null) {
            viewModelScope.launch {
                repository.saveArtifactVersion(
                    threadId = threadId,
                    messageId = updated.messageId,
                    artifactId = updated.id,
                    title = updated.title,
                    format = updated.format,
                    nextVersion = updated.version,
                    content = updated.content
                ).onFailure { err ->
                    _uiState.update {
                        it.copy(artifacts = prevArts, statusNotice = "Could not save artifact version: ${err.localizedMessage}")
                    }
                }
            }
        }
    }

    private fun executeNewTurn(
        existingThreadId: String?,
        parentMessageId: String?,
        userBranchIndex: Int,
        prompt: String,
        imageUri: String?
    ) {
        val state = _uiState.value
        val citations = EduAskRetriever.retrieve(
            query = prompt,
            subjectFilter = state.selectedSubject,
            chapterFilter = state.chapterFocus,
            notes = notesCorpus,
            questions = questionsCorpus
        )
        val history = EduAskTreeEngine.buildHistoryForTurn(state.allMessages, parentMessageId)
        val title = EduAskTreeEngine.generateThreadTitle(prompt)

        viewModelScope.launch {
            val ids = if (isLive && repository != null) {
                val res = if (existingThreadId == null) {
                    repository.createThreadWithTurn(
                        title = title,
                        subject = state.selectedSubject,
                        chapter = state.chapterFocus,
                        language = state.selectedLanguage,
                        mode = state.selectedMode,
                        difficulty = state.selectedDifficulty,
                        prompt = prompt,
                        imageUri = imageUri
                    )
                } else {
                    repository.appendTurnPair(
                        threadId = existingThreadId,
                        parentMessageId = parentMessageId,
                        userBranchIndex = userBranchIndex,
                        mode = state.selectedMode,
                        difficulty = state.selectedDifficulty,
                        language = state.selectedLanguage,
                        subject = state.selectedSubject,
                        chapter = state.chapterFocus,
                        prompt = prompt,
                        imageUri = imageUri
                    )
                }
                res.getOrElse { err ->
                    _uiState.update { it.copy(statusNotice = "Could not save message: ${err.localizedMessage}") }
                    return@launch
                }
            } else {
                val threadId = existingThreadId ?: "thr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val userMsgId = "msg_u_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val assistantMsgId = "msg_a_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                if (existingThreadId == null) {
                    val newThread = EduAskThreadUi(
                        id = threadId,
                        title = title,
                        subject = state.selectedSubject,
                        chapter = state.chapterFocus,
                        language = state.selectedLanguage,
                        mode = state.selectedMode,
                        difficulty = state.selectedDifficulty,
                        activeLeafMessageId = assistantMsgId,
                        messageCount = 2
                    )
                    _uiState.update { cur ->
                        cur.copy(threads = listOf(newThread) + cur.threads, activeThreadId = threadId)
                    }
                }
                val userMsg = EduAskMessageUi(
                    id = userMsgId,
                    threadId = threadId,
                    parentMessageId = parentMessageId,
                    branchIndex = userBranchIndex,
                    role = EduAskRole.USER,
                    content = prompt,
                    status = EduAskMessageStatus.COMPLETED,
                    mode = state.selectedMode,
                    difficulty = state.selectedDifficulty,
                    language = state.selectedLanguage,
                    imageUri = imageUri
                )
                val assistantMsg = EduAskMessageUi(
                    id = assistantMsgId,
                    threadId = threadId,
                    parentMessageId = userMsgId,
                    branchIndex = 0,
                    role = EduAskRole.ASSISTANT,
                    content = "",
                    status = EduAskMessageStatus.STREAMING,
                    modelId = if (isLive) "gemini-4-hydrogen" else "preview-rag-only",
                    mode = state.selectedMode,
                    difficulty = state.selectedDifficulty,
                    language = state.selectedLanguage
                )
                upsertLocalMessage(threadId, userMsg, updateLeaf = false)
                upsertLocalMessage(threadId, assistantMsg, updateLeaf = true)
                EduAskRepository.TurnIds(threadId, userMsgId, assistantMsgId)
            }

            if (existingThreadId == null && isLive) {
                _uiState.update { it.copy(activeThreadId = ids.threadId) }
                attachThreadObservers(ids.threadId)
            }

            val req = EduAskStreamRequest(
                userId = uid ?: "preview_local",
                threadId = ids.threadId,
                userMessageId = ids.userMessageId,
                assistantMessageId = ids.assistantMessageId,
                branchIndex = 0,
                prompt = prompt,
                imageUri = imageUri,
                language = state.selectedLanguage,
                gradeClass = studentGradeClass,
                board = studentBoard,
                subject = state.selectedSubject,
                chapter = state.chapterFocus,
                mode = state.selectedMode,
                difficulty = state.selectedDifficulty,
                hintsOnlyLock = state.hintsOnlyLock,
                history = history,
                citations = citations
            )
            launchStream(req, existingContentPrefix = "")
        }
    }

    private fun launchStream(request: EduAskStreamRequest, existingContentPrefix: String) {
        activeStreamJob?.cancel()
        lastCheckpointRequest = request

        activeStreamJob = viewModelScope.launch {
            val contentBuf = StringBuilder(existingContentPrefix)
            if (existingContentPrefix.isNotEmpty() && !existingContentPrefix.endsWith("\n")) {
                contentBuf.append("\n")
            }
            var modelId = if (isLive) "gemini-4-hydrogen" else "preview-rag-only"
            val citations = ArrayList<EduAskCitationUi>()
            val toolCalls = LinkedHashMap<String, EduAskToolCallUi>()
            var usage = EduAskUsageUi()
            var artifactId: String? = null
            var errorCode: EduAskErrorCode? = null
            var errorMsg: String? = null
            var finalStatus = EduAskMessageStatus.COMPLETED
            var canResume = false

            _uiState.update {
                it.copy(
                    streamState = EduAskActiveStreamState(
                        isStreaming = true,
                        streamId = request.streamId,
                        threadId = request.threadId,
                        messageId = request.assistantMessageId,
                        modelId = modelId,
                        phase = StreamPhase.QUEUED,
                        partialText = contentBuf.toString()
                    )
                )
            }

            try {
                aiAdapter.streamTurn(request).collect { event ->
                    when (event) {
                        is EduAskStreamEvent.Meta -> {
                            modelId = event.modelId
                            _uiState.update {
                                it.copy(streamState = it.streamState.copy(modelId = modelId))
                            }
                        }
                        is EduAskStreamEvent.Phase -> {
                            _uiState.update {
                                it.copy(streamState = it.streamState.copy(phase = event.phase))
                            }
                        }
                        is EduAskStreamEvent.ToolCall -> {
                            toolCalls[event.callId] = EduAskToolCallUi(
                                callId = event.callId,
                                name = event.name,
                                status = event.status,
                                summary = event.summary
                            )
                        }
                        is EduAskStreamEvent.Citation -> {
                            citations += EduAskCitationUi(
                                index = event.index,
                                documentId = event.documentId,
                                chunkId = event.chunkId,
                                title = event.title,
                                subject = event.subject,
                                chapter = event.chapter,
                                page = event.page,
                                score = event.score,
                                quote = event.quote,
                                spanStart = event.spanStart,
                                spanEnd = event.spanEnd
                            )
                        }
                        is EduAskStreamEvent.Delta -> {
                            contentBuf.append(event.text)
                            _uiState.update {
                                it.copy(
                                    streamState = it.streamState.copy(
                                        seq = event.seq,
                                        partialText = contentBuf.toString()
                                    )
                                )
                            }
                        }
                        is EduAskStreamEvent.ArtifactPatch -> {
                            artifactId = event.artifactId
                            val art = EduAskArtifactUi(
                                id = event.artifactId,
                                threadId = request.threadId,
                                messageId = request.assistantMessageId,
                                title = event.title,
                                format = event.format,
                                version = event.nextVersion,
                                content = event.unifiedDiffOrContent
                            )
                            val updatedArts = listOf(art) + _uiState.value.artifacts.filterNot { it.id == art.id }
                            localArtifactsByThread[request.threadId] = updatedArts
                            _uiState.update { it.copy(artifacts = updatedArts) }
                            if (isLive && repository != null) {
                                repository.saveArtifactVersion(
                                    threadId = request.threadId,
                                    messageId = request.assistantMessageId,
                                    artifactId = art.id,
                                    title = art.title,
                                    format = art.format,
                                    nextVersion = art.version,
                                    content = art.content
                                )
                            }
                        }
                        is EduAskStreamEvent.Usage -> {
                            usage = EduAskUsageUi(
                                inputTokens = event.inputTokens,
                                outputTokens = event.outputTokens,
                                reasoningTokens = event.reasoningTokens,
                                estimatedCostUsd = event.estimatedCostUsd,
                                latencyMs = event.latencyMs
                            )
                        }
                        is EduAskStreamEvent.Error -> {
                            errorCode = event.code
                            errorMsg = event.message
                            finalStatus = EduAskMessageStatus.ERROR
                            canResume = event.retryable
                        }
                        is EduAskStreamEvent.Done -> {
                            if (event.finishReason == com.example.data.eduask.FinishReason.ABORT) {
                                finalStatus = EduAskMessageStatus.ABORTED
                                canResume = contentBuf.isNotBlank()
                            }
                        }
                    }
                }
            } catch (_: CancellationException) {
                finalStatus = EduAskMessageStatus.ABORTED
                canResume = contentBuf.isNotBlank()
                errorMsg = "Generation stopped. Resume anytime from where it paused."
                EduAskLogger.log(
                    level = "INFO",
                    event = "stream_aborted",
                    requestId = request.requestId,
                    traceId = request.traceId,
                    userId = request.userId,
                    conversationId = request.threadId,
                    streamId = request.streamId
                )
            } finally {
                withContext(NonCancellable) {
                    val followUps = if (finalStatus == EduAskMessageStatus.COMPLETED && contentBuf.isNotBlank()) {
                        buildFollowUps(request.mode, request.subject)
                    } else {
                        emptyList()
                    }
                    persistOrUpdateMessage(
                        threadId = request.threadId,
                        messageId = request.assistantMessageId,
                        content = contentBuf.toString(),
                        status = finalStatus,
                        modelId = modelId,
                        citations = citations,
                        toolCalls = toolCalls.values.toList(),
                        followUps = followUps,
                        artifactId = artifactId,
                        usage = usage,
                        errorCode = errorCode,
                        errorMessage = errorMsg
                    )
                    _uiState.update {
                        it.copy(
                            streamState = EduAskActiveStreamState(
                                isStreaming = false,
                                modelId = modelId,
                                phase = if (finalStatus == EduAskMessageStatus.ABORTED) StreamPhase.ABORTED else StreamPhase.DONE,
                                canResumeFromCheckpoint = canResume,
                                checkpointError = if (canResume) errorMsg else null
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun persistOrUpdateMessage(
        threadId: String,
        messageId: String,
        content: String,
        status: EduAskMessageStatus,
        modelId: String,
        citations: List<EduAskCitationUi>,
        toolCalls: List<EduAskToolCallUi>,
        followUps: List<String>,
        artifactId: String?,
        usage: EduAskUsageUi,
        errorCode: EduAskErrorCode?,
        errorMessage: String?
    ) {
        if (isLive && repository != null) {
            repository.commitMessageState(
                threadId = threadId,
                messageId = messageId,
                content = content,
                status = status,
                modelId = modelId,
                citations = citations,
                toolCalls = toolCalls,
                followUps = followUps,
                artifactId = artifactId,
                usage = usage,
                errorCode = errorCode,
                errorMessage = errorMessage
            )
        } else {
            val currentList = localMessagesByThread[threadId].orEmpty()
            val updated = currentList.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        content = content,
                        status = status,
                        modelId = modelId,
                        citations = citations,
                        toolCalls = toolCalls,
                        followUpPrompts = followUps,
                        artifactId = artifactId,
                        usage = usage,
                        errorCode = errorCode,
                        errorMessage = errorMessage
                    )
                } else msg
            }
            localMessagesByThread[threadId] = updated
            if (_uiState.value.activeThreadId == threadId) {
                val leaf = _uiState.value.threads.firstOrNull { it.id == threadId }?.activeLeafMessageId ?: messageId
                _uiState.update {
                    it.copy(
                        allMessages = updated,
                        activePath = EduAskTreeEngine.resolveActivePath(updated, leaf)
                    )
                }
            }
        }
    }

    private fun upsertLocalMessage(threadId: String, message: EduAskMessageUi, updateLeaf: Boolean) {
        val updated = (localMessagesByThread[threadId].orEmpty().filterNot { it.id == message.id } + message)
            .sortedBy { it.createdAtMillis }
        localMessagesByThread[threadId] = updated
        _uiState.update { cur ->
            val updatedThreads = cur.threads.map {
                if (it.id == threadId) {
                    it.copy(
                        activeLeafMessageId = if (updateLeaf) message.id else it.activeLeafMessageId,
                        messageCount = updated.size,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else it
            }
            val leaf = if (updateLeaf) message.id else updatedThreads.firstOrNull { it.id == threadId }?.activeLeafMessageId
            cur.copy(
                threads = updatedThreads,
                activeThreadId = threadId,
                allMessages = updated,
                activePath = EduAskTreeEngine.resolveActivePath(updated, leaf)
            )
        }
    }

    private fun buildFollowUps(mode: EduAskMode, subject: String): List<String> {
        val scope = subject.takeIf { it != "All" } ?: "this topic"
        return when (mode) {
            EduAskMode.SOCRATIC -> listOf("Give me the next hint", "Check my approach")
            EduAskMode.PRACTICE_QS -> listOf("Grade my answers", "Give 3 harder questions")
            EduAskMode.ARTIFACT_NOTES -> listOf("Turn this into flashcards", "Add a worked numerical")
            else -> listOf("Test me on $scope", "Explain with a simpler analogy")
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeStreamJob?.cancel()
        threadsObserverJob?.cancel()
        messagesObserverJob?.cancel()
        artifactsObserverJob?.cancel()
    }
}
