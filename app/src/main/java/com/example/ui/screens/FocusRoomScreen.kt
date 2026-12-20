package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FirestoreFocusSession
import com.example.data.model.FocusDayStat
import com.example.data.model.FocusPreset
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet
import kotlinx.coroutines.delay

@Composable
fun FocusRoomScreen(
    dailyGoalMinutes: Int,
    studiedMinutesToday: Int,
    sessions: List<FirestoreFocusSession>,
    onCompleteSession: (label: String, subject: String, minutes: Int, sessionType: String) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedPreset by remember { mutableStateOf(FocusPreset.POMODORO) }
    var useCustom by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableIntStateOf(35) }
    var sessionLabel by remember { mutableStateOf("Board Exam Revision") }
    var selectedSubject by remember { mutableStateOf("Mathematics") }

    val activeMinutes = if (useCustom) customMinutes else selectedPreset.minutes
    var remainingSeconds by remember(selectedPreset, useCustom, customMinutes) { mutableIntStateOf(activeMinutes * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            val type = if (useCustom) "CUSTOM" else selectedPreset.name
            onCompleteSession(
                sessionLabel.ifBlank { selectedPreset.label },
                selectedSubject,
                activeMinutes,
                type
            )
            // Automatically transition focus -> short break or break -> Pomodoro
            if (!useCustom && !selectedPreset.isBreak) {
                selectedPreset = FocusPreset.SHORT_BREAK
            } else {
                selectedPreset = FocusPreset.POMODORO
                useCustom = false
            }
        }
    }

    val weeklyStats = remember(sessions) {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val grouped = sessions.filter { !it.sessionType.endsWith("BREAK") }.groupBy { it.dayLabel.take(3) }
        days.map { d -> FocusDayStat(d, grouped[d].orEmpty().sumOf { it.durationMinutes }) }
    }

    val progress = (1f - (remainingSeconds.toFloat() / (activeMinutes * 60).coerceAtLeast(1))).coerceIn(0f, 1f)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeLabel = String.format("%02d:%02d", mins, secs)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("focus_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text("Focus Room", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Distraction-free Pomodoro, deep study & productivity logs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FocusPreset.entries) { preset ->
                        FilterChip(
                            selected = !useCustom && selectedPreset == preset,
                            onClick = {
                                isRunning = false
                                useCustom = false
                                selectedPreset = preset
                            },
                            label = { Text(preset.label) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = useCustom,
                            onClick = {
                                isRunning = false
                                useCustom = true
                            },
                            label = { Text("Custom (${customMinutes}m)") }
                        )
                    }
                }
            }

            if (useCustom) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Custom Duration: $customMinutes minutes", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = customMinutes.toFloat(),
                            onValueChange = {
                                isRunning = false
                                customMinutes = it.toInt()
                            },
                            valueRange = 10f..120f,
                            steps = 21
                        )
                    }
                }
            }

            // Main Timer Ring
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 26.dp) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PillTag(
                            label = if (!useCustom && selectedPreset.isBreak) "Recharge Break" else "Deep Focus Mode",
                            color = if (!useCustom && selectedPreset.isBreak) edu.success else CyanGlow
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 16.dp.toPx()
                                drawArc(
                                    color = edu.glassBorder,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(CyanGlow, ElectricBlue, VibrantViolet, NeonPurple, CyanGlow)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = timeLabel,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 44.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (useCustom) "Custom Session" else selectedPreset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = edu.accentCyan
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    remainingSeconds = activeMinutes * 60
                                },
                                modifier = Modifier.testTag("focus_reset_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset timer", modifier = Modifier.size(18.dp))
                            }
                            GradientButton(
                                text = if (isRunning) "Pause" else "Start Focus",
                                icon = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                onClick = { isRunning = !isRunning },
                                modifier = Modifier.testTag("focus_start_pause_button")
                            )
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    val elapsedMins = ((activeMinutes * 60 - remainingSeconds) / 60).coerceAtLeast(1)
                                    val type = if (useCustom) "CUSTOM" else selectedPreset.name
                                    onCompleteSession(sessionLabel.ifBlank { selectedPreset.label }, selectedSubject, elapsedMins, type)
                                    remainingSeconds = activeMinutes * 60
                                },
                                modifier = Modifier.testTag("focus_log_now_button")
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Finish and log session", modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = sessionLabel,
                            onValueChange = { sessionLabel = it },
                            label = { Text("What are you studying?") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Mathematics", "Physics", "Chemistry", "Biology", "English", "Revision")) { subj ->
                                FilterChip(selected = selectedSubject == subj, onClick = { selectedSubject = subj }, label = { Text(subj) })
                            }
                        }
                    }
                }
            }

            // Daily Goal Progress
            item {
                val goalFrac = (studiedMinutesToday.toFloat() / dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Daily Study Goal", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("$studiedMinutesToday / $dailyGoalMinutes mins logged today", style = MaterialTheme.typography.bodySmall, color = edu.accentCyan)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(60, 120, 180).forEach { goal ->
                                FilterChip(selected = dailyGoalMinutes == goal, onClick = { onUpdateDailyGoal(goal) }, label = { Text("${goal / 60}h") })
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { goalFrac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = edu.success,
                        trackColor = edu.glassBorder
                    )
                }
            }

            // Weekly Productivity Bar Chart
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    val totalWeek = weeklyStats.sumOf { it.minutes }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Weekly Productivity Report", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        PillTag("$totalWeek mins", CyanGlow)
                    }
                    Spacer(Modifier.height(12.dp))
                    val maxMins = (weeklyStats.maxOfOrNull { it.minutes } ?: 30).coerceAtLeast(30)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val slotW = size.width / weeklyStats.size
                        val barW = (slotW * 0.55f).coerceAtMost(48f)
                        weeklyStats.forEachIndexed { idx, stat ->
                            val frac = (stat.minutes.toFloat() / maxMins).coerceIn(0.05f, 1f)
                            val barH = size.height * 0.85f * frac
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    if (stat.minutes > 0) listOf(CyanGlow, ElectricBlue, VibrantViolet)
                                    else listOf(edu.glassBorder, edu.glassBorder)
                                ),
                                topLeft = Offset(x, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weeklyStats.forEach { stat ->
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${stat.minutes}m", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = edu.accentCyan)
                                Text(stat.dayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Session History
            item {
                Text("Study Session History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            if (sessions.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = edu.accentCyan)
                            Spacer(Modifier.width(10.dp))
                            Text("Complete your first Focus Room session to start building real productivity history.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(sessions.take(15), key = { it.id.ifBlank { "${it.dateKey}_${it.label}_${it.durationMinutes}" } }) { s ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${s.subject} • ${s.dateKey} (${s.dayLabel})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            PillTag("${s.durationMinutes} min", if (s.sessionType.endsWith("BREAK")) edu.success else ElectricBlue)
                        }
                    }
                }
            }
        }
    }
}
