package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ClassChatMessageEntity
import com.example.data.model.LiveClassEntity
import com.example.data.model.LivePollState
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple

@Composable
fun LiveClassroomScreen(
    classes: List<LiveClassEntity>,
    chatMessages: List<ClassChatMessageEntity>,
    livePoll: LivePollState,
    isScreenSharing: Boolean,
    handRaised: Boolean,
    onToggleReminder: (LiveClassEntity) -> Unit,
    onMarkAttended: (LiveClassEntity) -> Unit,
    onToggleNotesDownload: (LiveClassEntity) -> Unit,
    onSendChat: (Int, String, Boolean) -> Unit,
    onVotePoll: (String) -> Unit,
    onToggleScreenShare: () -> Unit,
    onToggleHandRaise: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var statusFilter by remember { mutableStateOf("ALL") }
    var draftMessage by remember { mutableStateOf("") }
    var markAsDoubt by remember { mutableStateOf(false) }

    val featured = classes.firstOrNull { it.status == "LIVE" } ?: classes.firstOrNull()
    val filteredClasses = classes.filter { statusFilter == "ALL" || it.status == statusFilter }
    val totalPollVotes = livePoll.options.sumOf { it.votes }.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("live_classroom_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Live Classes",
                subtitle = "Interactive classroom, polls, doubt queue & recordings"
            )
        }

        // Featured Live Stage Banner
        if (featured != null) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_live_class_1797622299811),
                            contentDescription = "Live classroom holographic whiteboard",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x440A102A), Color(0xCC0A102A))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag(featured.scheduleTime, if (featured.status == "LIVE") MaterialTheme.colorScheme.error else CyanGlow)
                                if (isScreenSharing) PillTag("Screen Shared", edu.success)
                            }
                            Column {
                                Text(featured.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "${featured.teacherName} • ${featured.attendees} attending • ${featured.subject}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDCE7FF)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientButton(
                            text = if (featured.isAttended) "Attended ✓" else "Join & Mark Attendance",
                            onClick = { onMarkAttended(featured) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onToggleHandRaise) {
                            Icon(
                                Icons.Default.FrontHand,
                                contentDescription = "Raise hand",
                                tint = if (handRaised) edu.streakGold else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onToggleScreenShare) {
                            Icon(
                                Icons.Default.PresentToAll,
                                contentDescription = "Toggle teacher screen share preview",
                                tint = if (isScreenSharing) edu.success else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Interactive Live Poll
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillTag("Live Poll", NeonPurple)
                    Text("$totalPollVotes responses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Text(livePoll.question, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                livePoll.options.forEach { opt ->
                    val pct = ((opt.votes.toFloat() / totalPollVotes) * 100).toInt()
                    val selected = livePoll.selectedOptionId == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable(enabled = livePoll.selectedOptionId == null) { onVotePoll(opt.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) ElectricBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, if (selected) ElectricBlue else edu.glassBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(opt.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                if (livePoll.selectedOptionId != null) {
                                    Text("$pct%", style = MaterialTheme.typography.labelLarge, color = edu.accentCyan)
                                }
                            }
                            if (livePoll.selectedOptionId != null) {
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { opt.votes.toFloat() / totalPollVotes },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (selected) edu.success else ElectricBlue,
                                    trackColor = edu.glassBorder
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Chat & Ask Doubt Queue
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Live Chat & Doubts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                chatMessages.takeLast(6).forEach { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (msg.senderRole == "TEACHER") ElectricBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                if (msg.senderRole == "TEACHER") Icon(Icons.Default.Verified, null, tint = CyanGlow, modifier = Modifier.size(14.dp))
                                if (msg.isDoubt) PillTag(if (msg.isAnswered) "Answered" else "Doubt", if (msg.isAnswered) edu.success else edu.warning)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(msg.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            if (msg.isAnswered && msg.answerText.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Teacher Reply: ${msg.answerText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = edu.success
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = markAsDoubt, onCheckedChange = { markAsDoubt = it })
                    Icon(Icons.Default.HelpOutline, null, tint = edu.warning, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tag as Doubt for teacher", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftMessage,
                        onValueChange = { draftMessage = it },
                        placeholder = { Text("Type message or question…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onSendChat(featured?.id ?: 1, draftMessage, markAsDoubt)
                            draftMessage = ""
                        },
                        modifier = Modifier.testTag("send_class_chat_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat", tint = edu.accentCyan)
                    }
                }
            }
        }

        // Schedule Filter & List
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "LIVE", "UPCOMING", "RECORDED").forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        items(filteredClasses, key = { it.id }) { live ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillTag(live.status, when (live.status) {
                        "LIVE" -> MaterialTheme.colorScheme.error
                        "UPCOMING" -> CyanGlow
                        else -> edu.success
                    })
                    Row {
                        IconButton(onClick = { onToggleReminder(live) }) {
                            Icon(
                                if (live.isReminderSet) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                contentDescription = "Toggle reminder",
                                tint = if (live.isReminderSet) edu.streakGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleNotesDownload(live) }) {
                            Icon(
                                if (live.isNotesDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                contentDescription = "Download class notes",
                                tint = if (live.isNotesDownloaded) edu.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(live.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("${live.teacherName} • ${live.subject} • ${live.scheduleTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("Notes: ${live.notesSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onMarkAttended(live) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (live.isAttended) "Attendance Recorded ✓" else "Mark Attendance (+30 XP)")
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
