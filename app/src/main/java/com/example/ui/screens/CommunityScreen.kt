package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityCategory
import com.example.data.model.FirestoreCommunityPost
import com.example.data.model.FirestoreCommunityReply
import com.example.ui.components.GlassCard
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet

@Composable
fun CommunityScreen(
    posts: List<FirestoreCommunityPost>,
    currentUserId: String,
    isAdminOrTeacher: Boolean,
    onCreatePost: (category: String, subject: String, chapter: String, title: String, body: String) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (postId: String, postTitle: String, reason: String) -> Unit,
    onBack: () -> Unit,
    hasMore: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    onCreatePostWithResource: ((category: String, subject: String, chapter: String, title: String, body: String, resourceUrl: String?) -> Unit)? = null,
    repliesByPost: Map<String, List<FirestoreCommunityReply>> = emptyMap(),
    onOpenReplies: (String) -> Unit = {},
    onAddReply: (postId: String, body: String, resourceUrl: String?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedCategory by remember { mutableStateOf("ALL") }
    var selectedRoom by remember { mutableStateOf("All Rooms") }
    var chapterFilter by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<FirestoreCommunityPost?>(null) }
    var replyTarget by remember { mutableStateOf<FirestoreCommunityPost?>(null) }

    val filtered = remember(posts, selectedCategory, selectedRoom, chapterFilter) {
        posts.filter { post ->
            val catOk = selectedCategory == "ALL" || post.category == selectedCategory
            val roomOk = selectedRoom == "All Rooms" || post.subject.equals(selectedRoom, ignoreCase = true)
            val chOk = chapterFilter.isBlank() ||
                post.chapter.contains(chapterFilter.trim(), ignoreCase = true) ||
                post.subject.contains(chapterFilter.trim(), ignoreCase = true)
            catOk && roomOk && chOk
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ElectricBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("new_community_post_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create community post")
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
                Column {
                    Text("Student Community", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("Discussions, chapter doubts, tips & weekly challenges", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All Rooms", "Mathematics", "Physics", "Chemistry", "Biology", "English", "Social Science")) { room ->
                    FilterChip(
                        selected = selectedRoom == room,
                        onClick = { selectedRoom = room },
                        label = { Text(room) }
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == "ALL",
                        onClick = { selectedCategory = "ALL" },
                        label = { Text("All") }
                    )
                }
                items(CommunityCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.label) }
                    )
                }
            }

            OutlinedTextField(
                value = chapterFilter,
                onValueChange = { chapterFilter = it },
                placeholder = { Text("Filter by subject or chapter…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.Forum, contentDescription = null, tint = edu.accentCyan, modifier = Modifier.size(36.dp))
                                Text("No community posts yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "Tap the + button to start a chapter discussion, ask a doubt, or share a study tip.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { post ->
                        val catLabel = CommunityCategory.entries.firstOrNull { it.name == post.category }?.label ?: "Discussion"
                        val catColor = when (post.category) {
                            CommunityCategory.DOUBT.name -> edu.warning
                            CommunityCategory.TIP.name -> edu.success
                            CommunityCategory.ACHIEVEMENT.name -> edu.streakGold
                            CommunityCategory.CHALLENGE.name -> VibrantViolet
                            CommunityCategory.CHAPTER.name -> CyanGlow
                            else -> ElectricBlue
                        }
                        val canDelete = isAdminOrTeacher || post.userId == currentUserId

                        GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 18.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PillTag(catLabel, catColor)
                                    if (post.subject.isNotBlank()) PillTag(post.subject, NeonPurple)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { reportTarget = post },
                                        modifier = Modifier.testTag("report_post_${post.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Flag,
                                            contentDescription = "Report post",
                                            tint = if (post.reportedCount > 0) edu.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (canDelete) {
                                        IconButton(
                                            onClick = { onDeletePost(post.id) },
                                            modifier = Modifier.testTag("delete_post_${post.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete post",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = post.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!post.resourceUrl.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Resource: ${post.resourceUrl}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanGlow,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${post.authorName} • ${post.authorRole.lowercase().replaceFirstChar { it.uppercase() }}" +
                                        if (post.chapter.isNotBlank()) " • ${post.chapter}" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = edu.accentCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        onOpenReplies(post.id)
                                        replyTarget = post
                                    },
                                    modifier = Modifier.testTag("replies_post_${post.id}")
                                ) {
                                    Text("Answers (${post.replyCount})", color = edu.accentCyan)
                                }
                                if (post.reportedCount > 0 && isAdminOrTeacher) {
                                    PillTag("${post.reportedCount} flag", edu.warning)
                                }
                            }
                        }
                    }
                    if (hasMore) {
                        item {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !isLoadingMore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("load_more_community_button")
                            ) {
                                Text(if (isLoadingMore) "Loading more…" else "Load More Posts")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Science") }
        var chapter by remember { mutableStateOf("") }
        var resourceUrl by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(CommunityCategory.DISCUSSION) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Community Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CommunityCategory.entries) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Write your doubt, tip or update…") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = resourceUrl, onValueChange = { resourceUrl = it }, label = { Text("Resource link (optional https://…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.trim().length >= 2 && body.trim().length >= 2,
                    onClick = {
                        val cleanUrl = resourceUrl.trim().ifBlank { null }
                        if (onCreatePostWithResource != null) {
                            onCreatePostWithResource(category.name, subject, chapter, title, body, cleanUrl)
                        } else {
                            onCreatePost(category.name, subject, chapter, title, body)
                        }
                        showCreateDialog = false
                    }
                ) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    replyTarget?.let { target ->
        val replies = repliesByPost[target.id].orEmpty()
        var replyText by remember { mutableStateOf("") }
        var replyLink by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("Answers: ${target.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (replies.isEmpty()) {
                        Text("No answers yet — be the first to help!", style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(modifier = Modifier.height(180.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(replies, key = { it.id.ifBlank { it.body } }) { rep ->
                                GlassCard(shapeRadius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                                    Text(rep.authorName, style = MaterialTheme.typography.labelLarge, color = edu.accentCyan)
                                    Text(rep.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    if (!rep.resourceUrl.isNullOrBlank()) {
                                        Text(rep.resourceUrl, style = MaterialTheme.typography.labelSmall, color = CyanGlow)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Write an answer…") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = replyLink, onValueChange = { replyLink = it }, label = { Text("Resource URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = replyText.isNotBlank(),
                    onClick = {
                        onAddReply(target.id, replyText.trim(), replyLink.trim().ifBlank { null })
                        replyText = ""
                        replyLink = ""
                    }
                ) { Text("Post Answer") }
            },
            dismissButton = {
                TextButton(onClick = { replyTarget = null }) { Text("Close") }
            }
        )
    }

    reportTarget?.let { target ->
        val reasons = listOf("Spam or off-topic", "Incorrect information", "Respectful conduct violation", "Other")
        var selectedReason by remember { mutableStateOf(reasons.first()) }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report Post for Review") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("\"${target.title}\"", style = MaterialTheme.typography.bodySmall)
                    reasons.forEach { r ->
                        FilterChip(
                            selected = selectedReason == r,
                            onClick = { selectedReason = r },
                            label = { Text(r) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReportPost(target.id, target.title, selectedReason)
                        reportTarget = null
                    }
                ) { Text("Submit Report") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("Cancel") }
            }
        )
    }
}
