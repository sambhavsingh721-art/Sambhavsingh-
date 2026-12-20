package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AnnouncementCategory
import com.example.data.model.FirestoreCommunityReport
import com.example.data.model.FounderProfileUi
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.VibrantViolet
import java.io.File
import java.io.FileOutputStream

@Composable
fun AdminBrandAndModerationTab(
    founders: List<FounderProfileUi>,
    reports: List<FirestoreCommunityReport>,
    onSaveFounder: (FounderProfileUi) -> Unit,
    onPostAnnouncement: (title: String, body: String, category: String) -> Unit,
    onResolveReport: (reportId: String) -> Unit,
    onDeleteReportedPost: (postId: String, reportId: String) -> Unit
) {
    val context = LocalContext.current
    val edu = LocalEduColors.current

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annCategory by remember { mutableStateOf(AnnouncementCategory.ANNOUNCEMENT) }

    var pendingPhotoFounderId by remember { mutableStateOf<String?>(null) }
    val founderPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val fId = pendingPhotoFounderId
        if (uri != null && fId != null) {
            try {
                val dir = File(context.filesDir, "founders").apply { mkdirs() }
                val dest = File(dir, "$fId.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                Toast.makeText(context, "Founder photo updated locally on this device!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Could not save photo: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
        pendingPhotoFounderId = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Edit Founder Profiles",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Changes save to Cloud Firestore (/founders) for authorized admins.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(founders, key = { it.id }) { founder ->
            var name by remember(founder.id, founder.name) { mutableStateOf(founder.name) }
            var designation by remember(founder.id, founder.designation) { mutableStateOf(founder.designation) }
            var bio by remember(founder.id, founder.bio) { mutableStateOf(founder.bio) }
            var photoUrl by remember(founder.id, founder.photoUrl) { mutableStateOf(founder.photoUrl.orEmpty()) }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(founder.instagramHandle, style = MaterialTheme.typography.titleSmall, color = CyanGlow)
                    PillTag("Order #${founder.displayOrder}", VibrantViolet)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Short Biography") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = photoUrl, onValueChange = { photoUrl = it }, label = { Text("Optional Public Photo URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            pendingPhotoFounderId = founder.id
                            founderPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                    GradientButton(
                        text = "Save",
                        icon = Icons.Default.Save,
                        onClick = {
                            onSaveFounder(
                                founder.copy(
                                    name = name.trim(),
                                    designation = designation.trim(),
                                    bio = bio.trim(),
                                    photoUrl = photoUrl.trim().ifBlank { null }
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_founder_${founder.id}")
                    )
                }
            }
        }

        // Official Announcements Publisher
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = edu.accentCyan)
                    Text("Publish Official Announcement", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnnouncementCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = annCategory == cat,
                            onClick = { annCategory = cat },
                            label = { Text(cat.label.substringBefore(" ")) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Announcement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Details / Update Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                GradientButton(
                    text = "Publish Update",
                    enabled = annTitle.trim().length >= 2 && annBody.trim().length >= 2,
                    onClick = {
                        onPostAnnouncement(annTitle, annBody, annCategory.name)
                        annTitle = ""
                        annBody = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_announcement_button")
                )
            }
        }

        // Community Moderation Queue
        item {
            val openReports = reports.filter { it.status == "OPEN" }
            Text("Community Moderation Queue (${openReports.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        val openReports = reports.filter { it.status == "OPEN" }
        if (openReports.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No pending community reports!", style = MaterialTheme.typography.bodySmall, color = edu.success)
                }
            }
        } else {
            items(openReports, key = { it.id }) { report ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    PillTag("Reported Post", edu.warning)
                    Spacer(Modifier.height(4.dp))
                    Text(report.postTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Reason: ${report.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onResolveReport(report.id) }) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dismiss")
                        }
                        TextButton(onClick = { onDeleteReportedPost(report.postId, report.id) }) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove Post", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
