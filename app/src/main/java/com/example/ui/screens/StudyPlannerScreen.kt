package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.engine.StudyPlannerEngine
import com.example.data.model.StudyPlanUi
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyPlannerScreen(
    defaultGrade: Int,
    currentPlan: StudyPlanUi?,
    isGenerating: Boolean,
    isLiveAiAvailable: Boolean,
    onGeneratePlan: (grade: Int, subjects: List<String>, examDateKey: String, dailyHours: Double, useAi: Boolean) -> Unit,
    onToggleItemComplete: (String) -> Unit,
    onAutoAdjust: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    val allSubjects = remember {
        listOf("Mathematics", "Physics", "Chemistry", "Biology", "English", "Social Science", "Accountancy", "Economics", "History")
    }
    var selectedGrade by remember { mutableIntStateOf(currentPlan?.gradeClass ?: defaultGrade) }
    val selectedSubjects = remember {
        mutableStateListOf<String>().apply {
            addAll(currentPlan?.subjects?.ifEmpty { null } ?: listOf("Mathematics", "Physics", "Chemistry"))
        }
    }
    var daysUntilExamPreset by remember { mutableIntStateOf(currentPlan?.daysRemaining ?: 30) }
    var dailyHours by remember { mutableDoubleStateOf(currentPlan?.dailyHours ?: 3.0) }
    var showPendingOnly by remember { mutableStateOf(false) }

    val examDateKey = remember(daysUntilExamPreset) { StudyPlannerEngine.defaultExamDateKey(daysUntilExamPreset) }

    val items = currentPlan?.items.orEmpty()
    val completedCount = items.count { it.completed }
    val pendingCount = items.size - completedCount
    val completionFraction = if (items.isNotEmpty()) completedCount.toFloat() / items.size else 0f

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("planner_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text("AI Study Planner", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Personalized timetable, pending chapters & auto-adjust", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Setup Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Configure Your Exam Plan", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(8.dp))
                    Text("Class: $selectedGrade", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (6..12).forEach { g ->
                            FilterChip(selected = selectedGrade == g, onClick = { selectedGrade = g }, label = { Text("$g") })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Subjects (${selectedSubjects.size} selected)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        allSubjects.forEach { subj ->
                            val picked = subj in selectedSubjects
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    if (picked && selectedSubjects.size > 1) selectedSubjects.remove(subj)
                                    else if (!picked) selectedSubjects.add(subj)
                                },
                                label = { Text(subj) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = edu.accentCyan, modifier = Modifier.size(18.dp))
                        Text("Exam Target: $examDateKey ($daysUntilExamPreset days)", style = MaterialTheme.typography.labelLarge)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 15, 30, 60, 90).forEach { d ->
                            FilterChip(
                                selected = daysUntilExamPreset == d,
                                onClick = { daysUntilExamPreset = d },
                                label = { Text("${d}d") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Daily Study Hours: ${String.format(Locale.US, "%.1f", dailyHours)} hrs/day", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = dailyHours.toFloat(),
                        onValueChange = { dailyHours = ((it * 2).toInt() / 2.0).coerceIn(1.0, 10.0) },
                        valueRange = 1f..10f,
                        steps = 17
                    )
                    Spacer(Modifier.height(8.dp))
                    if (isLiveAiAvailable) {
                        GradientButton(
                            text = if (isGenerating) "Generating with Gemini AI…" else "Generate AI Timetable",
                            icon = Icons.Default.AutoAwesome,
                            enabled = !isGenerating,
                            onClick = { onGeneratePlan(selectedGrade, selectedSubjects.toList(), examDateKey, dailyHours, true) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_ai_plan_button")
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        enabled = !isGenerating,
                        onClick = { onGeneratePlan(selectedGrade, selectedSubjects.toList(), examDateKey, dailyHours, false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("generate_smart_plan_button")
                    ) {
                        Text(if (isLiveAiAvailable) "Quick Smart Timetable (Instant)" else "Generate Smart Timetable")
                    }
                    if (isGenerating) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = edu.accentCyan)
                            Text("Building personalized chapter sequence…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (currentPlan != null && items.isNotEmpty()) {
                // Progress Summary & Auto-Adjust
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(ElectricBlue, VibrantViolet)))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                PillTag(if (currentPlan.generatedByAi) "AI Generated" else "Smart Timetable", Color.White)
                                Text(
                                    "$completedCount / ${items.size} done",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            LinearProgressIndicator(
                                progress = { completionFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = CyanGlow,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("$pendingCount pending topics • Exam in ${currentPlan.daysRemaining}d", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE0E7FF))
                                OutlinedButton(
                                    onClick = onAutoAdjust,
                                    modifier = Modifier.testTag("auto_adjust_plan_button")
                                ) {
                                    Icon(Icons.Default.Autorenew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto-Adjust", color = Color.White)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !showPendingOnly, onClick = { showPendingOnly = false }, label = { Text("All (${items.size})") })
                        FilterChip(selected = showPendingOnly, onClick = { showPendingOnly = true }, label = { Text("Pending ($pendingCount)") })
                    }
                }

                val visible = if (showPendingOnly) items.filterNot { it.completed } else items
                items(visible, key = { it.id }) { task ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleItemComplete(task.id) }
                            .testTag("plan_task_${task.id}"),
                        shapeRadius = 16.dp,
                        contentPadding = PaddingValues(14.dp),
                        borderColor = if (task.priority == "URGENT" && !task.completed) edu.warning.copy(alpha = 0.55f) else null
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (task.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (task.completed) "Completed" else "Mark completed",
                                tint = if (task.completed) edu.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.topic,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = "Day ${task.dayNumber} (${task.dateLabel}) • ${task.subject} • ${task.durationHours}h",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PillTag(
                                label = task.priority,
                                color = when (task.priority) {
                                    "URGENT" -> MaterialTheme.colorScheme.error
                                    "HIGH" -> NeonPurple
                                    "REVISION" -> edu.success
                                    else -> CyanGlow
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
