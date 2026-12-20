package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.eduask.EduAskArtifactUi
import com.example.data.eduask.EduAskCitationUi
import com.example.data.eduask.EduAskThreadUi
import com.example.ui.components.PillTag
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.VibrantViolet

@Composable
fun EduAskThreadsDialog(
    threads: List<EduAskThreadUi>,
    activeThreadId: String?,
    onDismiss: () -> Unit,
    onSelectThread: (String) -> Unit,
    onNewChat: () -> Unit,
    onRenameThread: (String, String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onDeleteThread: (String) -> Unit
) {
    val edu = LocalEduColors.current
    var search by remember { mutableStateOf("") }
    var renamingThread by remember { mutableStateOf<EduAskThreadUi?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    val filtered = remember(threads, search) {
        val q = search.trim().lowercase()
        threads
            .filter {
                q.isBlank() ||
                    it.title.lowercase().contains(q) ||
                    it.subject.lowercase().contains(q) ||
                    it.chapter.lowercase().contains(q)
            }
            .sortedWith(compareByDescending<EduAskThreadUi> { it.pinned }.thenByDescending { it.updatedAtMillis })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("EduAsk Threads", style = MaterialTheme.typography.titleLarge)
                IconButton(
                    onClick = {
                        onNewChat()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("threads_new_chat_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Start new EduAsk thread", tint = ElectricBlue)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search threads…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("threads_search_input")
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (threads.isEmpty()) "No saved threads yet. Start asking!" else "No matching threads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { thread ->
                            val isActive = thread.id == activeThreadId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActive) ElectricBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) ElectricBlue else edu.glassBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectThread(thread.id)
                                        onDismiss()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = thread.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${thread.mode.label} • ${thread.subject} • ${thread.messageCount} msgs",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onTogglePin(thread.id, !thread.pinned) }) {
                                            Icon(
                                                imageVector = if (thread.pinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (thread.pinned) "Unpin thread" else "Pin thread",
                                                tint = if (thread.pinned) VibrantViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(onClick = {
                                            renamingThread = thread
                                            renameDraft = thread.title
                                        }) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Rename thread",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteThread(thread.id) }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Delete thread",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )

    if (renamingThread != null) {
        AlertDialog(
            onDismissRequest = { renamingThread = null },
            title = { Text("Rename Thread") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(100) },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = renamingThread
                    if (target != null && renameDraft.isNotBlank()) {
                        onRenameThread(target.id, renameDraft.trim())
                    }
                    renamingThread = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingThread = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun EduAskCitationDialog(
    citation: EduAskCitationUi,
    onDismiss: () -> Unit
) {
    val edu = LocalEduColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = null, tint = edu.accentCyan) },
        title = {
            Text(
                text = "[${citation.index}] ${citation.title}",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillTag(label = citation.subject, color = ElectricBlue)
                    PillTag(label = "p.${citation.page}", color = VibrantViolet)
                    PillTag(label = "RRF ${(citation.score * 100).toInt()}%", color = EmeraldSuccess)
                }
                if (citation.chapter.isNotBlank()) {
                    Text(
                        text = "Chapter: ${citation.chapter}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, edu.glassBorder)
                ) {
                    Text(
                        text = "\"${citation.quote}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Verified span [${citation.spanStart}..${citation.spanEnd}] from EduLift Library",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun EduAskArtifactDialog(
    artifact: EduAskArtifactUi,
    onDismiss: () -> Unit,
    onSaveNewVersion: (artifact: EduAskArtifactUi, newTitle: String, newContent: String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var isEditing by remember(artifact.id, artifact.version) { mutableStateOf(false) }
    var draftTitle by remember(artifact.id, artifact.version) { mutableStateOf(artifact.title) }
    var draftContent by remember(artifact.id, artifact.version) { mutableStateOf(artifact.content) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = VibrantViolet, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = artifact.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${artifact.format} • v${artifact.version}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { clipboard.setText(AnnotatedString(draftContent)) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy artifact text", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { isEditing = !isEditing }) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Close else Icons.Default.Edit,
                        contentDescription = if (isEditing) "Exit edit mode" else "Edit artifact",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isEditing) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it.take(140) },
                        label = { Text("Artifact Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftContent,
                        onValueChange = { draftContent = it.take(30_000) },
                        label = { Text("Markdown Study Sheet") },
                        minLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = artifact.content,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isEditing) {
                Button(
                    onClick = {
                        onSaveNewVersion(artifact, draftTitle.trim().ifBlank { artifact.title }, draftContent)
                        isEditing = false
                    },
                    modifier = Modifier.testTag("artifact_save_version_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save v${artifact.version + 1}")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (isEditing) {
                TextButton(onClick = {
                    draftTitle = artifact.title
                    draftContent = artifact.content
                    isEditing = false
                }) { Text("Discard") }
            }
        }
    )
}

@Composable
fun EduAskEditUserMessageDialog(
    initialPrompt: String,
    onDismiss: () -> Unit,
    onConfirmBranch: (String) -> Unit
) {
    var draft by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit & Branch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Creates a new sibling branch from this turn while keeping the original conversation intact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(4_000) },
                    label = { Text("Edited prompt") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branch_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (draft.isNotBlank()) onConfirmBranch(draft.trim())
                    onDismiss()
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.testTag("edit_branch_confirm_button")
            ) {
                Text("Send Branch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
