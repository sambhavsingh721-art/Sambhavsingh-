package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppDestination
import com.example.data.model.StudentProfileEntity
import com.example.ui.components.EduLiftFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet

private data class MoreMenuEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val destination: AppDestination
)

@Composable
fun MoreHubScreen(
    profile: StudentProfileEntity,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onSignOut: () -> Unit = {},
    isPreviewMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    val items = listOf(
        MoreMenuEntry("Career Navigator", "Class 9–12 streams, careers, exams & quiz", Icons.Default.Explore, CyanGlow, AppDestination.CareerNavigator),
        MoreMenuEntry("Smart Rank Predictor", "Estimated score band & mock readiness report", Icons.Default.Insights, NeonPurple, AppDestination.RankPredictor),
        MoreMenuEntry("AI Study Planner", "AI timetable, exam countdown & auto-adjust", Icons.Default.CalendarMonth, ElectricBlue, AppDestination.StudyPlanner),
        MoreMenuEntry("Focus Room", "25m Pomodoro, 50m Deep Focus & weekly report", Icons.Default.SelfImprovement, VibrantViolet, AppDestination.FocusRoom),
        MoreMenuEntry("National Leaderboard", "Daily, weekly & monthly ranks + privacy switch", Icons.Default.Leaderboard, edu.streakGold, AppDestination.NationalLeaderboard),
        MoreMenuEntry("Daily Quiz Challenge", "10 daily questions, timer & leaderboard", Icons.Default.Quiz, CyanGlow, AppDestination.DailyQuiz),
        MoreMenuEntry("Smart Revision Mode", "Weak chapters, mistakes, formulas & terms", Icons.Default.Psychology, VibrantViolet, AppDestination.SmartRevision),
        MoreMenuEntry("Doubt Discussion Community", "Subject rooms, threaded replies & moderation", Icons.Default.Forum, Color(0xFF38BDF8), AppDestination.Community),
        MoreMenuEntry("Digital Library", "NCERT solutions, notes, formula sheets & mind maps", Icons.AutoMirrored.Filled.MenuBook, edu.success, AppDestination.NotesLibrary),
        MoreMenuEntry("Smart Exam Simulator", "1h, 2h, 3h & custom countdown tests", Icons.Default.Timer, ElectricBlue, AppDestination.ExamSimulator()),
        MoreMenuEntry("PYQ Vault", "Board papers, marking schemes & repeats", Icons.Default.HistoryEdu, VibrantViolet, AppDestination.PyqHub),
        MoreMenuEntry("Sample Papers", "CBSE, ICSE & State Board full mocks", Icons.Default.Description, CyanGlow, AppDestination.SamplePapers),
        MoreMenuEntry("Video Lectures", "Full chapters, shorts & playback speed", Icons.Default.PlayCircle, Color(0xFFEC4899), AppDestination.VideoLectures),
        MoreMenuEntry("Student Progress Report", "Hours, accuracy graphs, weak chapters & trends", Icons.Default.Analytics, edu.warning, AppDestination.Analytics),
        MoreMenuEntry("Achievements & Certificates", "Streaks, XP, badges & PDF certificates", Icons.Default.EmojiEvents, edu.streakGold, AppDestination.Gamification),
        MoreMenuEntry("About & Founders", "Education Beyond Boundaries & @eduliftofficial", Icons.Default.Info, Color(0xFFDD2A7B), AppDestination.AboutFounders),
        MoreMenuEntry("Admin & Teacher Panel", "Edit founders, announcements, questions & doubts", Icons.Default.AdminPanelSettings, NeonPurple, AppDestination.AdminTeacherPanel)
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Explore EduLift Verse",
                subtitle = "${profile.name} • Class ${profile.gradeClass} • ${profile.board}"
            )
        }
        items(items) { entry ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNavigate(entry.destination) },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(entry.color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(entry.icon, contentDescription = entry.title, tint = entry.color, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode, null, tint = edu.accentCyan)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Dark Theme", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Switch between glass dark and bright light mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = isDarkMode, onCheckedChange = { onToggleDarkMode() })
                }
            }
        }
        item {
            val actionColor = if (isPreviewMode) edu.accentCyan else MaterialTheme.colorScheme.error
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (isPreviewMode) "more_sign_in_card" else "sign_out_card"),
                onClick = onSignOut,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(actionColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = if (isPreviewMode) "Sign in with Google" else "Sign Out",
                            tint = actionColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isPreviewMode) "Sign in with Google" else "Sign Out",
                            style = MaterialTheme.typography.titleMedium,
                            color = actionColor
                        )
                        Text(
                            if (isPreviewMode) "Optional before publish — sync progress, Gemini AI & Admin access"
                            else profile.email.ifBlank { "Sign out of your Google account" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            EduLiftFooter(onOpenAbout = { onNavigate(AppDestination.AboutFounders) })
            Spacer(Modifier.height(12.dp))
        }
    }
}
