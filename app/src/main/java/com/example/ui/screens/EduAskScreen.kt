package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.eduask.EduAskActiveStreamState
import com.example.data.eduask.EduAskArtifactUi
import com.example.data.eduask.EduAskCitationUi
import com.example.data.eduask.EduAskDifficulty
import com.example.data.eduask.EduAskMessageStatus
import com.example.data.eduask.EduAskMessageUi
import com.example.data.eduask.EduAskMode
import com.example.data.eduask.EduAskRole
import com.example.data.eduask.EduAskThreadUi
import com.example.data.eduask.EduAskTreeEngine
import com.example.data.eduask.StreamPhase
import com.example.ui.components.GlassCard
import com.example.ui.components.PillTag
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.RoseError
import com.example.ui.theme.VibrantViolet

data class EduAskUiState(
    val threads: List<EduAskThreadUi> = emptyList(),
    val activeThreadId: String? = null,
    val allMessages: List<EduAskMessageUi> = emptyList(),
    val activePath: List<EduAskMessageUi> = emptyList(),
    val artifacts: List<EduAskArtifactUi> = emptyList(),
    val selectedLanguage: String = "English",
    val selectedMode: EduAskMode = EduAskMode.STANDARD,
    val selectedDifficulty: EduAskDifficulty = EduAskDifficulty.STANDARD,
    val selectedSubject: String = "All",
    val chapterFocus: String = "",
    val hintsOnlyLock: Boolean = false,
    val streamState: EduAskActiveStreamState = EduAskActiveStreamState(),
    val isLiveAiEnabled: Boolean = true,
    val statusNotice: String? = null
)

@Composable
fun EduAskScreen(
    state: EduAskUiState,
    onSelectThread: (String) -> Unit,
    onNewChat: () -> Unit,
    onRenameThread: (String, String) -> Unit,
    onTogglePinThread: (String, Boolean) -> Unit,
    onDeleteThread: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onModeChange: (EduAskMode) -> Unit,
    onDifficultyChange: (EduAskDifficulty) -> Unit,
    onSubjectChange: (String) -> Unit,
    onChapterChange: (String) -> Unit,
    onToggleHintsOnlyLock: () -> Unit,
    onSendPrompt: (prompt: String, imageUri: String?) -> Unit,
    onStopStreaming: () -> Unit,
    onResumeCheckpoint: () -> Unit,
    onSwitchBranch: (messageId: String) -> Unit,
    onRegenerateMessage: (EduAskMessageUi) -> Unit,
    onContinueMessage: (EduAskMessageUi) -> Unit,
    onEditAndBranch: (EduAskMessageUi, String) -> Unit,
    onSaveArtifactVersion: (EduAskArtifactUi, String, String) -> Unit,
    onDismissNotice: () -> Unit,
    onRequestSignIn: (() -> Unit)? = null
) {
    val edu = LocalEduColors.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var draftPrompt by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<String?>(null) }
    var showThreadsDialog by remember { mutableStateOf(false) }
    var inspectedCitation by remember { mutableStateOf<EduAskCitationUi?>(null) }
    var inspectedArtifact by remember { mutableStateOf<EduAskArtifactUi?>(null) }
    var editingUserMessage by remember { mutableStateOf<EduAskMessageUi?>(null) }
    var showChapterField by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) attachedImageUri = uri.toString()
    }

    val activeThread = remember(state.threads, state.activeThreadId) {
        state.threads.firstOrNull { it.id == state.activeThreadId }
    }
    val subjects = remember { listOf("All", "Mathematics", "Physics", "Chemistry", "Biology", "English", "Social Science") }

    LaunchedEffect(state.activePath.size, state.streamState.partialText.length) {
        if (state.activePath.isNotEmpty()) {
            listState.animateScrollToItem(state.activePath.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        // Top EduAsk Workspace Bar
        GlassCard(
            shapeRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showThreadsDialog = true },
                    modifier = Modifier.testTag("eduask_threads_button")
                ) {
                    Icon(Icons.Default.Forum, contentDescription = "Open EduAsk threads", tint = ElectricBlue)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = activeThread?.title ?: "EduAsk",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (state.streamState.isStreaming) {
                            PillTag(label = state.streamState.phase.label, color = CyanGlow)
                        }
                    }
                    Text(
                        text = if (state.isLiveAiEnabled) {
                            "${state.streamState.modelId} • ${state.selectedMode.label}"
                        } else {
                            "Preview RAG Mode • Sign in for Gemini AI"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.artifacts.isNotEmpty()) {
                    IconButton(
                        onClick = { inspectedArtifact = state.artifacts.first() },
                        modifier = Modifier.testTag("eduask_artifact_button")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = "Open Study Sheet artifact", tint = VibrantViolet)
                    }
                }
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("eduask_new_chat_button")
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = "New EduAsk chat", tint = edu.accentCyan)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Control Strip: Language, Mode, Difficulty, Hints-Only Lock, Subject
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("English", "Hindi").forEach { lang ->
                FilterChip(
                    selected = state.selectedLanguage == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang, fontSize = 12.sp) }
                )
            }
            EduAskMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.selectedMode == mode,
                    onClick = { onModeChange(mode) },
                    label = { Text(mode.label, fontSize = 12.sp) },
                    modifier = Modifier.testTag("eduask_mode_${mode.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.hintsOnlyLock,
                onClick = onToggleHintsOnlyLock,
                leadingIcon = {
                    Icon(
                        imageVector = if (state.hintsOnlyLock) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (state.hintsOnlyLock) "Hints Only ON" else "Hints Only", fontSize = 12.sp) },
                modifier = Modifier.testTag("eduask_hints_lock_chip")
            )
            EduAskDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = state.selectedDifficulty == diff,
                    onClick = { onDifficultyChange(diff) },
                    label = { Text(diff.label, fontSize = 12.sp) }
                )
            }
            subjects.forEach { subj ->
                FilterChip(
                    selected = state.selectedSubject == subj,
                    onClick = { onSubjectChange(subj) },
                    label = { Text(subj, fontSize = 12.sp) }
                )
            }
            FilterChip(
                selected = showChapterField || state.chapterFocus.isNotBlank(),
                onClick = { showChapterField = !showChapterField },
                label = { Text(state.chapterFocus.ifBlank { "Chapter" }, fontSize = 12.sp) }
            )
        }

        if (showChapterField) {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = state.chapterFocus,
                onValueChange = onChapterChange,
                placeholder = { Text("Optional chapter focus (e.g. Electricity, Optics)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (state.chapterFocus.isNotBlank()) {
                        IconButton(onClick = { onChapterChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear chapter focus")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!state.statusNotice.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.statusNotice,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissNotice) { Text("OK") }
                }
            }
        }

        if (!state.isLiveAiEnabled && onRequestSignIn != null) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElectricBlue.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sign in with Google for live EduAsk streaming & saved threads.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRequestSignIn) { Text("Sign In") }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Conversation Thread
        if (state.activePath.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.widthIn(max = 520.dp),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricBlue, VibrantViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                        }
                        Text(
                            text = "EduAsk — Your AI Study Workspace",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ask directly, branch answers with Edit & Regenerate, switch Socratic Hints-Only mode, or build versioned Study Sheets grounded in your EduLift library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val starters = listOf(
                            "Derive Ohm's Law & solve a circuit example",
                            "Quiz me on Quadratic Equations (Class 10)",
                            "Create a revision sheet for Light Reflection"
                        )
                        starters.forEach { starter ->
                            OutlinedButton(
                                onClick = { draftPrompt = starter },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(starter, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(state.activePath, key = { it.id }) { msg ->
                    val siblings = remember(state.allMessages, msg.id, msg.parentMessageId) {
                        EduAskTreeEngine.getSiblings(state.allMessages, msg)
                    }
                    val siblingIndex = siblings.indexOfFirst { it.id == msg.id }.coerceAtLeast(0)
                    val linkedArtifact = remember(state.artifacts, msg.artifactId, msg.id) {
                        state.artifacts.firstOrNull { it.id == msg.artifactId || it.messageId == msg.id }
                    }
                    val isThisStreaming = state.streamState.isStreaming && state.streamState.messageId == msg.id

                    if (msg.role == EduAskRole.USER) {
                        EduAskUserBubble(
                            message = msg,
                            siblings = siblings,
                            siblingIndex = siblingIndex,
                            onSwitchBranch = onSwitchBranch,
                            onEdit = { editingUserMessage = msg }
                        )
                    } else {
                        EduAskAssistantCard(
                            message = msg,
                            displayText = if (isThisStreaming && state.streamState.partialText.isNotEmpty()) {
                                state.streamState.partialText
                            } else {
                                msg.content
                            },
                            isStreaming = isThisStreaming,
                            phase = if (isThisStreaming) state.streamState.phase else null,
                            siblings = siblings,
                            siblingIndex = siblingIndex,
                            artifact = linkedArtifact,
                            onSwitchBranch = onSwitchBranch,
                            onCopy = { clipboard.setText(AnnotatedString(msg.content)) },
                            onRegenerate = { onRegenerateMessage(msg) },
                            onContinue = { onContinueMessage(msg) },
                            onOpenCitation = { inspectedCitation = it },
                            onOpenArtifact = { inspectedArtifact = it },
                            onFollowUp = { prompt ->
                                onSendPrompt(prompt, null)
                            }
                        )
                    }
                }
            }
        }

        // Resume / Retry from Checkpoint Banner (never clears composer draft)
        if (state.streamState.canResumeFromCheckpoint && !state.streamState.isStreaming) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoseError.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, RoseError.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = RoseError, modifier = Modifier.size(20.dp))
                    Text(
                        text = state.streamState.checkpointError ?: "Stream paused. Resume from the saved checkpoint.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = onResumeCheckpoint,
                        modifier = Modifier.testTag("eduask_resume_checkpoint_button")
                    ) {
                        Text("Resume")
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Image Attachment Preview
        if (attachedImageUri != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                AsyncImage(
                    model = attachedImageUri,
                    contentDescription = "Attached doubt photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Image attached for multimodal doubt analysis",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { attachedImageUri = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove attached image")
                }
            }
        }

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("eduask_attach_image_button")
            ) {
                Icon(Icons.Default.Image, contentDescription = "Attach question image", tint = ElectricBlue)
            }
            OutlinedTextField(
                value = draftPrompt,
                onValueChange = { draftPrompt = it.take(4_000) },
                placeholder = { Text("Ask EduAsk anything…") },
                minLines = 1,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("eduask_composer_input")
            )
            if (state.streamState.isStreaming) {
                IconButton(
                    onClick = onStopStreaming,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(RoseError)
                        .testTag("eduask_stop_button")
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop generating", tint = Color.White)
                }
            } else {
                val canSend = draftPrompt.isNotBlank() || attachedImageUri != null
                IconButton(
                    onClick = {
                        val promptToSend = draftPrompt.trim()
                        val img = attachedImageUri
                        onSendPrompt(promptToSend, img)
                        draftPrompt = ""
                        attachedImageUri = null
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (canSend) Brush.linearGradient(listOf(ElectricBlue, VibrantViolet))
                            else Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.4f)))
                        )
                        .testTag("eduask_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = Color.White)
                }
            }
        }
    }

    if (showThreadsDialog) {
        EduAskThreadsDialog(
            threads = state.threads,
            activeThreadId = state.activeThreadId,
            onDismiss = { showThreadsDialog = false },
            onSelectThread = onSelectThread,
            onNewChat = onNewChat,
            onRenameThread = onRenameThread,
            onTogglePin = onTogglePinThread,
            onDeleteThread = onDeleteThread
        )
    }

    inspectedCitation?.let { citation ->
        EduAskCitationDialog(
            citation = citation,
            onDismiss = { inspectedCitation = null }
        )
    }

    inspectedArtifact?.let { artifact ->
        EduAskArtifactDialog(
            artifact = artifact,
            onDismiss = { inspectedArtifact = null },
            onSaveNewVersion = { art, title, content ->
                onSaveArtifactVersion(art, title, content)
                inspectedArtifact = null
            }
        )
    }

    editingUserMessage?.let { msg ->
        EduAskEditUserMessageDialog(
            initialPrompt = msg.content,
            onDismiss = { editingUserMessage = null },
            onConfirmBranch = { updated -> onEditAndBranch(msg, updated) }
        )
    }
}

@Composable
private fun EduAskUserBubble(
    message: EduAskMessageUi,
    siblings: List<EduAskMessageUi>,
    siblingIndex: Int,
    onSwitchBranch: (String) -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
            color = ElectricBlue.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (message.imageUri != null) {
                    AsyncImage(
                        model = message.imageUri,
                        contentDescription = "Uploaded doubt image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (siblings.size > 1) {
                BranchSwitcher(siblings, siblingIndex, onSwitchBranch)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit and branch prompt", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun EduAskAssistantCard(
    message: EduAskMessageUi,
    displayText: String,
    isStreaming: Boolean,
    phase: StreamPhase?,
    siblings: List<EduAskMessageUi>,
    siblingIndex: Int,
    artifact: EduAskArtifactUi?,
    onSwitchBranch: (String) -> Unit,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onOpenCitation: (EduAskCitationUi) -> Unit,
    onOpenArtifact: (EduAskArtifactUi) -> Unit,
    onFollowUp: (String) -> Unit
) {
    val edu = LocalEduColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shapeRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VibrantViolet, modifier = Modifier.size(16.dp))
                    Text("EduAsk", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    PillTag(
                        label = when {
                            isStreaming && phase != null -> phase.label
                            message.status == EduAskMessageStatus.ABORTED -> "Stopped"
                            message.status == EduAskMessageStatus.ERROR -> "Paused"
                            else -> message.mode.label
                        },
                        color = when {
                            message.status == EduAskMessageStatus.ERROR -> RoseError
                            message.status == EduAskMessageStatus.ABORTED -> AmberWarning
                            isStreaming -> CyanGlow
                            else -> ElectricBlue
                        }
                    )
                }
                if (isStreaming) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }

            if (message.toolCalls.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.toolCalls.forEach { tc ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(12.dp), tint = edu.accentCyan)
                                Text(tc.summary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (displayText.isNotBlank()) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else if (isStreaming) {
                Text(
                    text = "${phase?.label ?: "Thinking"}…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (!message.errorMessage.isNullOrBlank()) {
                Text(
                    text = message.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseError
                )
            }

            if (message.citations.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.citations.forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onOpenCitation(c) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                Text("[${c.index}] ${c.title.take(22)}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                            }
                        }
                    }
                }
            }

            if (artifact != null) {
                OutlinedButton(
                    onClick = { onOpenArtifact(artifact) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open ${artifact.title} (v${artifact.version})")
                }
            }

            if (!isStreaming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (siblings.size > 1) {
                            BranchSwitcher(siblings, siblingIndex, onSwitchBranch)
                        }
                        IconButton(onClick = onCopy) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy response", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onRegenerate) {
                            Icon(Icons.Default.Refresh, contentDescription = "Regenerate sibling answer", modifier = Modifier.size(16.dp))
                        }
                        if (message.status == EduAskMessageStatus.ABORTED || message.content.length > 80) {
                            IconButton(onClick = onContinue) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Continue generating", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (message.usage.outputTokens > 0) {
                        Text(
                            text = "${message.usage.outputTokens} tok • ${message.usage.latencyMs}ms",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (message.followUpPrompts.isNotEmpty() && !isStreaming) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.followUpPrompts.forEach { follow ->
                        FilterChip(
                            selected = false,
                            onClick = { onFollowUp(follow) },
                            label = { Text(follow, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchSwitcher(
    siblings: List<EduAskMessageUi>,
    siblingIndex: Int,
    onSwitchBranch: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = {
                if (siblingIndex > 0) onSwitchBranch(siblings[siblingIndex - 1].id)
            },
            enabled = siblingIndex > 0
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous branch", modifier = Modifier.size(16.dp))
        }
        Text(
            text = "${siblingIndex + 1}/${siblings.size}",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp
        )
        IconButton(
            onClick = {
                if (siblingIndex < siblings.lastIndex) onSwitchBranch(siblings[siblingIndex + 1].id)
            },
            enabled = siblingIndex < siblings.lastIndex
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next branch", modifier = Modifier.size(16.dp))
        }
    }
}
