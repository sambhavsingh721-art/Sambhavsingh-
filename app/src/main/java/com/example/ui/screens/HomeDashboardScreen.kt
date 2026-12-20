package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppDestination
import com.example.data.model.AppTab
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.LiveClassEntity
import com.example.data.model.ScheduleItem
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudyPlanUi
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.EduLiftFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatMiniCard
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeDashboardScreen(
    profile: StudentProfileEntity,
    isDarkMode: Boolean,
    scheduleItems: List<ScheduleItem>,
    upcomingClasses: List<LiveClassEntity>,
    recentAttempts: List<ExamAttemptEntity>,
    onToggleDarkMode: () -> Unit,
    onUpdateClassBoard: (Int, String) -> Unit,
    onToggleSchedule: (Int) -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onStartQuickExam: () -> Unit,
    studyPlan: StudyPlanUi? = null,
    unlockedBadgesCount: Int = 0,
    hidePublicProfile: Boolean = false,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var showProfilePicker by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val firstName = profile.name.substringBefore(" ").ifBlank { "Student" }
    val pendingPlanCount = studyPlan?.items?.count { !it.completed } ?: 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Welcome back, Student Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showProfilePicker = true }
                        .padding(vertical = 4.dp)
                        .testTag("profile_picker_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricBlue, VibrantViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.name.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "EDULIFT VERSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = edu.accentCyan
                        )
                        Text(
                            text = "Welcome back, $firstName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Class ${profile.gradeClass} • ${profile.board} • ${profile.roleName.lowercase().replaceFirstChar { it.uppercase() }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onNavigate(AppDestination.AdminTeacherPanel) },
                        modifier = Modifier.testTag("open_panel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Teacher and Admin Panel",
                            tint = edu.accentCyan
                        )
                    }
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle light and dark theme",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // 2. Continue Learning Hero Banner
        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 })
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1797622299435),
                        contentDescription = "EduLift Verse hero banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE0090E26), Color(0x992E1065), Color(0x447C3AED))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillTag(label = "Class ${profile.gradeClass} • ${profile.board}", color = CyanGlow)
                            PillTag(label = "${profile.xpPoints} XP", color = edu.streakGold)
                        }
                        Column {
                            Text(
                                text = "Learn Today. Lead Tomorrow.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${profile.completedChapters}/${profile.totalChapters} chapters completed • ${profile.streakDays}-day streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDCE7FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(12.dp))
                            GradientButton(
                                text = "Continue Learning",
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                onClick = { onSelectTab(AppTab.PRACTICE) },
                                modifier = Modifier.testTag("continue_learning_button")
                            )
                        }
                    }
                }
            }
        }

        // Daily Study Goal Ring + Quick Stats
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 22.dp) {
                val goalProgress = (profile.studiedMinutesToday.toFloat() / profile.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressRing(
                        progress = goalProgress,
                        size = 80.dp,
                        strokeWidth = 9.dp,
                        centerTitle = "${(goalProgress * 100).roundToInt()}%",
                        centerSubtitle = "GOAL"
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Study Goal",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${profile.studiedMinutesToday} / ${profile.dailyGoalMinutes} mins completed today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { goalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = edu.accentCyan,
                            trackColor = edu.glassBorder
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap your avatar above to switch Class 6–12 or Board",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMiniCard(
                        icon = Icons.Default.LocalFireDepartment,
                        label = "Daily Streak",
                        value = "${profile.streakDays} days",
                        accent = edu.streakGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        icon = Icons.Default.Schedule,
                        label = "Total Hours",
                        value = String.format(Locale.US, "%.1f h", profile.totalStudyHours),
                        accent = CyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMiniCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = "Chapters Done",
                        value = "${profile.completedChapters}/${profile.totalChapters}",
                        accent = edu.success,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        icon = Icons.Default.Bolt,
                        label = "XP Points",
                        value = "${profile.xpPoints}",
                        accent = NeonPurple,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Upcoming Live Classes
        item {
            SectionHeader(
                title = "Upcoming Live Classes",
                actionLabel = "View All",
                onActionClick = { onSelectTab(AppTab.CLASSES) }
            )
            Spacer(Modifier.height(8.dp))
            if (upcomingClasses.isEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shapeRadius = 18.dp,
                    onClick = { onSelectTab(AppTab.CLASSES) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = edu.accentCyan)
                        Text(
                            "No classes scheduled yet. Open Live Classes to browse schedules & recordings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(upcomingClasses.take(4)) { live ->
                        GlassCard(
                            modifier = Modifier.width(260.dp),
                            shapeRadius = 18.dp,
                            onClick = { onSelectTab(AppTab.CLASSES) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = if (live.status == "LIVE") MaterialTheme.colorScheme.error else edu.accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                PillTag(
                                    label = live.scheduleTime,
                                    color = if (live.status == "LIVE") MaterialTheme.colorScheme.error else edu.accentCyan
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = live.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${live.teacherName} • ${live.subject}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 4. Daily Quiz Spotlight
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_quiz_card"),
                shapeRadius = 20.dp,
                onClick = { onNavigate(AppDestination.DailyQuiz) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(CyanGlow, ElectricBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = "Daily Quiz", tint = Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Daily Quiz Challenge", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                PillTag("10 Qs", edu.streakGold)
                            }
                            Text(
                                "Timed quiz, instant explanations, XP rewards & daily rank",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Start Daily Quiz", tint = edu.accentCyan)
                }
            }
        }

        // 5. Practice Questions Subject Launcher
        item {
            SectionHeader(
                title = "Practice Questions",
                subtitle = "Jump into chapter-wise question bank",
                actionLabel = "All",
                onActionClick = { onSelectTab(AppTab.PRACTICE) }
            )
            Spacer(Modifier.height(8.dp))
            val quickSubjects = listOf(
                "Mathematics" to ElectricBlue,
                "Physics" to CyanGlow,
                "Chemistry" to VibrantViolet,
                "Biology" to edu.success,
                "English" to NeonPurple
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickSubjects) { (subj, color) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = color.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(AppTab.PRACTICE) }
                            .testTag("practice_subject_${subj.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(subj, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // 6. Board Exam Preparation
        item {
            SectionHeader(title = "Board Exam Preparation", subtitle = "CBSE, ICSE & State Board essentials")
            Spacer(Modifier.height(10.dp))
            val prepTiles = listOf(
                HubTile("PYQ Vault", "Past papers", Icons.Default.HistoryEdu, VibrantViolet) { onNavigate(AppDestination.PyqHub) },
                HubTile("Sample Papers", "Latest pattern", Icons.Default.Description, CyanGlow) { onNavigate(AppDestination.SamplePapers) },
                HubTile("Smart Exam", "Timed simulator", Icons.Default.Timer, ElectricBlue) { onStartQuickExam() },
                HubTile("Smart Revision", "Weak chapters", Icons.Default.Psychology, NeonPurple) { onNavigate(AppDestination.SmartRevision) }
            )
            HubTileGrid(tiles = prepTiles)
        }

        // 7. AI Personal Tutor Spotlight
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_ai_tutor_card"),
                shapeRadius = 20.dp,
                onClick = { onSelectTab(AppTab.AI_TUTOR) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(VibrantViolet, ElectricBlue))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Personal Tutor", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("AI Personal Tutor", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            PillTag("24/7 EN/HI", NeonPurple)
                        }
                        Text(
                            "Text or photo doubts, step-by-step solutions, simple examples & practice MCQs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open AI Personal Tutor", tint = edu.accentCyan)
                }
            }
        }

        // 8. Study Planner & 9. Focus Room (Side-by-side glass cards)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_study_planner_card"),
                    shapeRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onNavigate(AppDestination.StudyPlanner) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Study Planner", tint = ElectricBlue)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Study Planner", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (studyPlan != null) {
                            "${studyPlan.daysRemaining}d left • $pendingPlanCount pending"
                        } else {
                            "AI timetable & exam tracker"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_focus_room_card"),
                    shapeRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onNavigate(AppDestination.FocusRoom) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VibrantViolet.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SelfImprovement, contentDescription = "Focus Room", tint = VibrantViolet)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Focus Room", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "25m Pomodoro, 50m Deep Focus & weekly report",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 10. Your Achievements & 11. National Leaderboard
        item {
            SectionHeader(title = "Achievements & Rankings", subtitle = "Real milestones & privacy-safe leaderboards")
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_achievements_card"),
                    shapeRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onNavigate(AppDestination.Gamification) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Your Achievements", tint = edu.streakGold, modifier = Modifier.size(22.dp))
                        Text("Your Achievements", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$unlockedBadgesCount badges",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = edu.streakGold,
                        fontSize = 16.sp
                    )
                    Text("PDF certificates & XP milestones", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_leaderboard_card"),
                    shapeRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onNavigate(AppDestination.NationalLeaderboard) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Leaderboard, contentDescription = "National Leaderboard", tint = edu.accentCyan, modifier = Modifier.size(22.dp))
                        Text("Leaderboard", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${profile.xpPoints} XP",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = edu.accentCyan,
                            fontSize = 16.sp
                        )
                        if (hidePublicProfile) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = "Public profile hidden", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text("Daily • Weekly • Monthly", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // More EduLift Verse Tools Grid
        item {
            SectionHeader(title = "More Learning Tools", subtitle = "Career, predictions, library & student community")
            Spacer(Modifier.height(10.dp))
            val moreTiles = listOf(
                HubTile("Career Navigator", "Class 9–12 streams", Icons.Default.Explore, CyanGlow) { onNavigate(AppDestination.CareerNavigator) },
                HubTile("Rank Predictor", "Estimated band", Icons.Default.Insights, NeonPurple) { onNavigate(AppDestination.RankPredictor) },
                HubTile("Digital Library", "NCERT & notes", Icons.AutoMirrored.Filled.MenuBook, edu.success) { onNavigate(AppDestination.NotesLibrary) },
                HubTile("Doubt Community", "Subject rooms", Icons.Default.Forum, Color(0xFF38BDF8)) { onNavigate(AppDestination.Community) },
                HubTile("Video Lectures", "Speed control", Icons.Default.PlayCircle, Color(0xFFEC4899)) { onNavigate(AppDestination.VideoLectures) },
                HubTile("Progress Report", "Charts & gaps", Icons.Default.Analytics, edu.warning) { onNavigate(AppDestination.Analytics) },
                HubTile("About & Founders", "Meet the team", Icons.Default.Info, Color(0xFFDD2A7B)) { onNavigate(AppDestination.AboutFounders) },
                HubTile("Live Classes", "Chat & polls", Icons.Default.Videocam, ElectricBlue) { onSelectTab(AppTab.CLASSES) }
            )
            HubTileGrid(tiles = moreTiles)
        }

        // Today's Learning Schedule
        item {
            SectionHeader(title = "Today's Schedule", subtitle = "Tap items to mark done (+25 XP)")
            Spacer(Modifier.height(8.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                scheduleItems.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleSchedule(idx) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (item.isCompleted) "Completed" else "Mark complete",
                            tint = if (item.isCompleted) edu.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${item.time} • ${item.subject}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PillTag(label = item.duration, color = ElectricBlue)
                    }
                }
            }
        }

        // Recent Test Results
        item {
            SectionHeader(
                title = "Recent Test Results",
                actionLabel = "Progress Report",
                onActionClick = { onNavigate(AppDestination.Analytics) }
            )
            Spacer(Modifier.height(8.dp))
            if (recentAttempts.isEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shapeRadius = 16.dp,
                    onClick = onStartQuickExam
                ) {
                    Text(
                        "No test attempts yet. Tap here to launch your first timed mock test!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentAttempts.take(3).forEach { attempt ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shapeRadius = 16.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            (if (attempt.scorePercent >= 75) edu.success else edu.warning).copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${attempt.scorePercent}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (attempt.scorePercent >= 75) edu.success else edu.warning
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(attempt.paperTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${attempt.subject} • ${attempt.correct}/${attempt.totalQuestions} correct • ${attempt.mode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            EduLiftFooter(onOpenAbout = { onNavigate(AppDestination.AboutFounders) })
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showProfilePicker) {
        var selectedGrade by remember { mutableIntStateOf(profile.gradeClass) }
        var selectedBoard by remember { mutableStateOf(profile.board) }
        val boards = listOf("CBSE", "ICSE", "State Board")
        AlertDialog(
            onDismissRequest = { showProfilePicker = false },
            icon = { Icon(Icons.Default.School, contentDescription = null) },
            title = { Text("Select Class & Board") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Class (6 to 12)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((6..12).toList()) { grade ->
                            FilterChip(
                                selected = selectedGrade == grade,
                                onClick = { selectedGrade = grade },
                                label = { Text("$grade") }
                            )
                        }
                    }
                    Text("Education Board", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        boards.forEach { board ->
                            FilterChip(
                                selected = selectedBoard == board,
                                onClick = { selectedBoard = board },
                                label = { Text(board) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateClassBoard(selectedGrade, selectedBoard)
                        showProfilePicker = false
                    }
                ) { Text("Save Profile") }
            },
            dismissButton = {
                TextButton(onClick = { showProfilePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HubTileGrid(tiles: List<HubTile>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_tile_${tile.title.lowercase().replace(" ", "_")}"),
                        shapeRadius = 16.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = tile.onClick
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tile.color.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(tile.icon, contentDescription = tile.title, tint = tile.color, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(tile.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tile.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private data class HubTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)
