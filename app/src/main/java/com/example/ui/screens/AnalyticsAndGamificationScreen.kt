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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.example.util.CertificateGenerator
import com.example.data.model.AchievementBadge
import com.example.data.model.ChapterAccuracy
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.LeaderboardEntry
import com.example.data.model.StudentProfileEntity
import com.example.data.model.SubjectPerformance
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.components.ScoreTrendLineChart
import com.example.ui.components.SubjectBarChart
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet

@Composable
fun AnalyticsAndGamificationScreen(
    initialTab: Int,
    profile: StudentProfileEntity,
    subjectPerformance: List<SubjectPerformance>,
    chapterAccuracies: List<ChapterAccuracy>,
    attempts: List<ExamAttemptEntity>,
    badges: List<AchievementBadge>,
    leaderboard: List<LeaderboardEntry>,
    weeklyRewardClaimed: Boolean,
    onClaimWeeklyReward: () -> Unit,
    onBack: () -> Unit,
    onOpenRankPredictor: (() -> Unit)? = null,
    focusMinutesWeek: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var reportPeriod by remember { mutableStateOf("Weekly") }

    val weakChapters = chapterAccuracies.filter { it.attempts > 0 && it.accuracy < 70 }
    val strongChapters = chapterAccuracies.filter { it.attempts > 0 && it.accuracy >= 75 }.sortedByDescending { it.accuracy }
    val trendScores = attempts.reversed().map { it.scorePercent }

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
            Column {
                Text(
                    text = if (selectedTab == 0) "Performance Analytics" else "Rewards & Streaks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (selectedTab == 0) "Weak/strong chapters, trends & study reports" else "XP points, badges, weekly challenges & ranks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Analytics") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Gamification") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Weekly", "Monthly").forEach { period ->
                            FilterChip(
                                selected = reportPeriod == period,
                                onClick = { reportPeriod = period },
                                label = { Text("$period Report") }
                            )
                        }
                    }
                }
                item {
                    val sortedAttempts = attempts.sortedBy { it.timestamp }
                    val avgMarks = attempts.map { it.scorePercent }.average().takeIf { !it.isNaN() }?.toInt() ?: 0
                    val improvement = if (sortedAttempts.size >= 2) sortedAttempts.last().scorePercent - sortedAttempts.first().scorePercent else 0
                    val activeSubj = subjectPerformance.filter { it.attempted > 0 }
                    val strongest = activeSubj.maxByOrNull { it.accuracy }?.subject ?: "—"
                    val weakest = activeSubj.minByOrNull { it.accuracy }?.subject ?: "—"
                    val chapterFrac = (profile.completedChapters.toFloat() / profile.totalChapters.coerceAtLeast(1)).coerceIn(0f, 1f)

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressRing(
                                    progress = chapterFrac,
                                    size = 76.dp,
                                    strokeWidth = 8.dp,
                                    centerTitle = "${(chapterFrac * 100).toInt()}%",
                                    centerSubtitle = "CHAPTERS"
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$reportPeriod Progress Report", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        if (reportPeriod == "Weekly") "${profile.studiedMinutesToday}m today • ${focusMinutesWeek}m Focus Room • ${profile.streakDays}d streak"
                                        else "${String.format("%.1f", profile.totalStudyHours)} hrs total • ${profile.completedChapters}/${profile.totalChapters} chapters",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = edu.accentCyan
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("Strongest: $strongest • Weakest: $weakest", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(modifier = Modifier.weight(1f), shapeRadius = 16.dp) {
                                Text("Total Study Hours", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format("%.1f h", profile.totalStudyHours), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = edu.accentCyan)
                            }
                            GlassCard(modifier = Modifier.weight(1f), shapeRadius = 16.dp) {
                                Text("Tests Attempted", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${attempts.size}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = NeonPurple)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassCard(modifier = Modifier.weight(1f), shapeRadius = 16.dp) {
                                Text("Average Marks", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$avgMarks%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = edu.success)
                            }
                            GlassCard(modifier = Modifier.weight(1f), shapeRadius = 16.dp) {
                                Text("Improvement", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${if (improvement >= 0) "+" else ""}$improvement%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    color = if (improvement >= 0) edu.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        onOpenRankPredictor?.let { openRank ->
                            GradientButton(
                                text = "Open Smart Rank Predictor",
                                icon = Icons.Default.TrendingUp,
                                onClick = openRank,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_rank_predictor_from_analytics")
                            )
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Subject-wise Accuracy", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(12.dp))
                        if (subjectPerformance.isEmpty()) {
                            Text("Attempt questions in Question Bank to see real subject accuracy.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            SubjectBarChart(items = subjectPerformance.take(5))
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, null, tint = edu.accentCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Test Score Improvement Graph", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (trendScores.isEmpty()) {
                            Text("Complete a mock test in Smart Exam Simulator to plot your score trend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            ScoreTrendLineChart(scores = trendScores)
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Weak Chapters (Needs Focus)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        if (weakChapters.isEmpty()) {
                            Text("Great job — no weak chapters detected!", style = MaterialTheme.typography.bodySmall)
                        } else {
                            weakChapters.take(4).forEach { ch ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${ch.chapter} (${ch.subject})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${ch.accuracy}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Strong Chapters", style = MaterialTheme.typography.titleMedium, color = edu.success)
                        Spacer(Modifier.height(8.dp))
                        strongChapters.take(4).forEach { ch ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${ch.chapter} (${ch.subject})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${ch.accuracy}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = edu.success)
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Personalized Suggestions", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        val weakest = weakChapters.firstOrNull()
                        Text(
                            if (weakest != null) {
                                "• Revisit ${weakest.chapter} (${weakest.accuracy}%) with the 7-min revision video & retry wrong answers.\n• Practice 2 Assertion & Reason sets daily to boost CBSE competency scores.\n• Attempt 1 full-length mock test every Sunday to sharpen exam pacing."
                            } else {
                                "• Maintain your ${profile.streakDays}-day streak by completing daily 30-min PYQ drills.\n• Challenge yourself with Hard-difficulty case-based questions."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        } else {
            val level = (profile.xpPoints / 500) + 1
            val xpInLevel = profile.xpPoints % 500
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressRing(
                                progress = xpInLevel / 500f,
                                size = 90.dp,
                                strokeWidth = 10.dp,
                                centerTitle = "LVL $level",
                                centerSubtitle = "$xpInLevel/500"
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                PillTag("${profile.streakDays}-Day Learning Streak", edu.streakGold)
                                Spacer(Modifier.height(6.dp))
                                Text("${profile.xpPoints} XP Earned", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${500 - xpInLevel} XP to reach Level ${level + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Weekly Challenge", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("Complete 5 study sessions or mock drills this week (+250 XP)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (profile.weeklyChallengeDone.toFloat() / profile.weeklyChallengeTarget).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = edu.streakGold,
                            trackColor = edu.glassBorder
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = if (weeklyRewardClaimed) "Reward Claimed ✓" else "Claim +250 XP Bonus",
                            enabled = !weeklyRewardClaimed,
                            onClick = onClaimWeeklyReward,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Text("Achievements & Certificates", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("Unlock achievements through real progress to download PDF certificates.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        badges.forEach { badge ->
                            val icon = when (badge.iconKey) {
                                "flame" -> Icons.Default.LocalFireDepartment
                                "book" -> Icons.AutoMirrored.Filled.MenuBook
                                "bolt" -> Icons.Default.Bolt
                                "timer" -> Icons.Default.Timer
                                "trophy" -> Icons.Default.EmojiEvents
                                else -> Icons.Default.Star
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (badge.unlocked) edu.streakGold.copy(alpha = 0.6f) else null
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        icon,
                                        contentDescription = badge.title,
                                        tint = if (badge.unlocked) edu.streakGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(badge.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text(badge.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    PillTag(
                                        label = if (badge.unlocked) "Unlocked" else "Locked",
                                        color = if (badge.unlocked) edu.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (badge.unlocked) {
                                    Spacer(Modifier.height(10.dp))
                                    GradientButton(
                                        text = "Download Certificate (PDF)",
                                        icon = Icons.Default.Download,
                                        onClick = {
                                            val result = CertificateGenerator.generateAndShareCertificate(
                                                context = context,
                                                studentName = profile.name,
                                                achievementTitle = badge.title,
                                                achievementSubtitle = badge.subtitle,
                                                boardLabel = "Class ${profile.gradeClass} • ${profile.board}"
                                            )
                                            result.onSuccess { msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.localizedMessage ?: "Failed to generate certificate", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("download_cert_${badge.title.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Leaderboard", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(leaderboard, key = { it.name }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (entry.isCurrentUser) ElectricBlue.copy(alpha = 0.2f) else edu.glassFill,
                        border = BorderStroke(1.dp, if (entry.isCurrentUser) CyanGlow else edu.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(if (entry.rank <= 3) listOf(edu.streakGold, NeonPurple) else listOf(ElectricBlue, VibrantViolet))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${entry.rank}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name + if (entry.isCurrentUser) " (You)" else "", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                val subText = if (entry.gradeLabel.startsWith("Daily Quiz")) {
                                    "${entry.gradeLabel} • ${entry.streakDays}s"
                                } else {
                                    "${entry.gradeLabel} • ${entry.streakDays}d streak"
                                }
                                Text(subText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val trailText = if (entry.gradeLabel.startsWith("Daily Quiz")) "${entry.xpPoints}%" else "${entry.xpPoints} XP"
                            Text(trailText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = edu.accentCyan)
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
