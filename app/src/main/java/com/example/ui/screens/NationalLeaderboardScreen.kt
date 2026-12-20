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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FirestoreDailyQuizEntry
import com.example.data.model.FirestoreLeaderboardProfile
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.StudentProfileEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet

@Composable
fun NationalLeaderboardScreen(
    profile: StudentProfileEntity,
    currentUserId: String,
    unlockedBadgesCount: Int,
    selectedPeriod: LeaderboardPeriod,
    dailyQuizEntries: List<FirestoreDailyQuizEntry>,
    rankedProfiles: List<FirestoreLeaderboardProfile>,
    hidePublicProfile: Boolean,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
    onToggleHideProfile: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    val tabIndex = LeaderboardPeriod.entries.indexOf(selectedPeriod).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("leaderboard_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text("National Leaderboard", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Daily, Weekly & Monthly XP, quiz ranks & privacy controls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SecondaryTabRow(selectedTabIndex = tabIndex) {
            LeaderboardPeriod.entries.forEach { period ->
                Tab(
                    selected = selectedPeriod == period,
                    onClick = { onSelectPeriod(period) },
                    text = { Text(period.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Privacy Control Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (hidePublicProfile) Icons.Default.VisibilityOff else Icons.Default.PrivacyTip,
                                contentDescription = "Privacy setting",
                                tint = if (hidePublicProfile) edu.warning else edu.accentCyan
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Hide Public Profile", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    if (hidePublicProfile) "Hidden — only you can see your stats."
                                    else "Visible by display name & XP only (email never shared).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = hidePublicProfile,
                            onCheckedChange = onToggleHideProfile,
                            modifier = Modifier.testTag("hide_profile_switch")
                        )
                    }
                }
            }

            // Your Standing Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(ElectricBlue, VibrantViolet)))
                        .padding(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            PillTag("Your Standing", Color.White)
                            Spacer(Modifier.height(6.dp))
                            Text(profile.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text("Class ${profile.gradeClass} • ${profile.board} • $unlockedBadgesCount Badges", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE0E7FF))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${profile.xpPoints} XP", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = edu.streakGold, modifier = Modifier.size(16.dp))
                                Text("${profile.streakDays}d streak", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }

            if (selectedPeriod == LeaderboardPeriod.DAILY) {
                item {
                    Text("Today's Daily Quiz Rankings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                if (dailyQuizEntries.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = edu.streakGold)
                                Spacer(Modifier.width(10.dp))
                                Text("No quiz entries recorded today yet. Complete today's Daily Quiz to claim #1!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    itemsIndexed(dailyQuizEntries, key = { _, e -> e.id.ifBlank { "${e.userId}_${e.dateKey}" } }) { idx, entry ->
                        val isMe = entry.userId == currentUserId
                        LeaderboardRankRow(
                            rank = idx + 1,
                            name = entry.displayName + if (isMe) " (You)" else "",
                            subtitle = "Quiz ${entry.score}/${entry.totalQuestions} • ${entry.timeTakenSeconds}s",
                            metric = "${entry.scorePercent}%",
                            highlight = isMe
                        )
                    }
                }
            } else {
                item {
                    Text(
                        "${selectedPeriod.label} National XP Rankings",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (rankedProfiles.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Public rankings appear automatically as students opt in and earn XP. Zero demo profiles are shown.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(rankedProfiles, key = { _, p -> p.userId.ifBlank { p.id } }) { idx, item ->
                        val isMe = item.userId == currentUserId
                        val metricVal = when (selectedPeriod) {
                            LeaderboardPeriod.WEEKLY -> "${item.weeklyXp} XP"
                            LeaderboardPeriod.MONTHLY -> "${item.monthlyXp} XP"
                            LeaderboardPeriod.DAILY -> "${item.xpPoints} XP"
                        }
                        LeaderboardRankRow(
                            rank = idx + 1,
                            name = item.displayName + if (isMe) " (You)" else "",
                            subtitle = "${item.gradeLabel} • ${item.streakDays}d streak • ${item.badgeCount} badges",
                            metric = metricVal,
                            highlight = isMe
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRankRow(
    rank: Int,
    name: String,
    subtitle: String,
    metric: String,
    highlight: Boolean
) {
    val edu = LocalEduColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) ElectricBlue.copy(alpha = 0.22f) else edu.glassFill,
        border = BorderStroke(1.dp, if (highlight) CyanGlow else edu.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (rank <= 3) listOf(edu.streakGold, NeonPurple)
                            else listOf(ElectricBlue, VibrantViolet)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("$rank", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(metric, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = edu.accentCyan)
        }
    }
}
