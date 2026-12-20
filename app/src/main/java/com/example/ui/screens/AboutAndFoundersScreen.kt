package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AnnouncementCategory
import com.example.data.model.FirestoreAnnouncement
import com.example.data.model.FounderProfileUi
import com.example.ui.components.EduLiftFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.INSTAGRAM_OFFICIAL_URL
import com.example.ui.components.InstagramLogoIcon
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet
import java.io.File

@Composable
fun AboutAndFoundersScreen(
    founders: List<FounderProfileUi>,
    announcements: List<FirestoreAnnouncement>,
    isAdminOrTeacher: Boolean,
    onEditFoundersClick: () -> Unit,
    onBack: () -> Unit,
    isGuestPreview: Boolean = false,
    guestUpdates: List<Pair<String, String>> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val edu = LocalEduColors.current

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("About EduLift Verse", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Learn Today. Lead Tomorrow.", style = MaterialTheme.typography.bodySmall, color = edu.accentCyan)
            }
            if (isAdminOrTeacher) {
                IconButton(
                    onClick = onEditFoundersClick,
                    modifier = Modifier.testTag("edit_founders_shortcut")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Founders in Admin Panel", tint = edu.accentCyan)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. ABOUT US
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0E1B4D), Color(0xFF2E1A6B), Color(0xFF141838))))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillTag("ABOUT EDULIFT", CyanGlow)
                        Text(
                            text = "Education Beyond Boundaries.",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Text(
                            text = "EDULIFT VERSE is an educational platform designed to make learning accessible, interactive and effective.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFE6EEFF)
                        )
                        Text(
                            text = "Our mission is to help students learn smarter through technology, quality educational resources, practice examinations and personalized learning experiences.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD8F6)
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, CyanGlow.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(18.dp))
                                    Text("Our Vision:", style = MaterialTheme.typography.titleSmall, color = CyanGlow, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "To build a digital learning ecosystem where every student gets an opportunity to improve and succeed.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 2. MEET OUR FOUNDERS
            item {
                SectionHeader(
                    title = "Meet Our Founders",
                    subtitle = "Leadership behind EduLift Verse",
                    actionLabel = if (isAdminOrTeacher) "Edit" else null,
                    onActionClick = if (isAdminOrTeacher) onEditFoundersClick else null
                )
            }

            items(founders, key = { it.id }) { founder ->
                val localPhotoFile = remember(founder.id, founder.photoUrl) {
                    File(context.filesDir, "founders/${founder.id}.jpg").takeIf { it.exists() }
                }
                val photoModel: Any? = when {
                    !founder.photoUrl.isNullOrBlank() -> founder.photoUrl
                    localPhotoFile != null -> localPhotoFile
                    else -> null
                }

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("founder_card_${founder.id}"),
                    shapeRadius = 22.dp,
                    borderColor = VibrantViolet.copy(alpha = 0.4f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (photoModel != null) {
                            AsyncImage(
                                model = photoModel,
                                contentDescription = "${founder.name} profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ElectricBlue, VibrantViolet))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = founder.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            PillTag(founder.designation, NeonPurple)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = founder.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                InstagramLogoIcon(size = 16.dp)
                                Text(
                                    text = founder.instagramHandle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = edu.accentCyan
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = founder.bio.ifBlank { "Biography can be added by an administrator in Admin Settings." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (founder.bio.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { openExternalUrl(context, founder.instagramUrl) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDD2A7B), contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("visit_ig_${founder.id}")
                    ) {
                        InstagramLogoIcon(size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Visit Instagram", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // 3. OFFICIAL EDULIFT INSTAGRAM
            item {
                SectionHeader(
                    title = "Official EduLift Instagram",
                    subtitle = "Follow updates, learning resources & new releases"
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shapeRadius = 22.dp,
                    borderColor = Color(0xFFDD2A7B).copy(alpha = 0.4f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InstagramLogoIcon(size = 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("EDULIFT VERSE", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("@eduliftofficial", style = MaterialTheme.typography.labelLarge, color = CyanGlow)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { openExternalUrl(context, INSTAGRAM_OFFICIAL_URL) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("follow_official_instagram_button")
                    ) {
                        InstagramLogoIcon(size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Follow Us on Instagram", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // 4. Announcements, Educational Updates & New Features (live Firestore)
            item {
                SectionHeader(
                    title = "Latest Announcements & Updates",
                    subtitle = "Official notices, study updates & feature releases"
                )
            }
            if (isGuestPreview && guestUpdates.isNotEmpty()) {
                items(guestUpdates) { (badge, description) ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 18.dp) {
                        PillTag(badge, CyanGlow)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = edu.accentCyan, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Showing built-in release highlights without login. Sign in with Google only if you want live admin announcements and personal cloud sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (announcements.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = edu.accentCyan, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "No official announcements published yet. Admins and teachers can post updates from the Admin Panel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(announcements, key = { it.id }) { ann ->
                    val label = AnnouncementCategory.entries.firstOrNull { it.name == ann.category }?.label ?: "Announcement"
                    val pillColor = when (ann.category) {
                        AnnouncementCategory.FEATURE.name -> VibrantViolet
                        AnnouncementCategory.UPDATE.name -> edu.success
                        else -> CyanGlow
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 18.dp) {
                        PillTag(label, pillColor)
                        Spacer(Modifier.height(6.dp))
                        Text(ann.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(ann.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 5. Branded Footer
            item {
                EduLiftFooter(onOpenAbout = { /* Already on About Us */ })
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
