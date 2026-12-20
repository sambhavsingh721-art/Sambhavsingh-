package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuestionType
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.viewmodel.ActiveExamState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartExamScreen(
    examState: ActiveExamState,
    defaultTitle: String,
    defaultSubject: String,
    onStartExam: (String, String, Int) -> Unit,
    onSelectAnswer: (Int, String) -> Unit,
    onToggleReview: (Int) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onSubmitExam: () -> Unit,
    onResetAndBack: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }

    // 1. Setup Lobby when no active exam is running
    if (!examState.isActive && !examState.isSubmitted) {
        var durationMins by remember { mutableFloatStateOf(60f) }
        var selectedSubject by remember { mutableStateOf(defaultSubject) }
        val subjects = listOf("All", "Mathematics", "Physics", "Chemistry", "Biology", "Science")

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
                Text("Smart Exam Simulator", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, null, tint = edu.accentCyan, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(defaultTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("Realistic countdown, palette tracking, mark for review & auto-submit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Select Duration Preset", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(60 to "1 Hour", 120 to "2 Hours", 180 to "3 Hours").forEach { (mins, label) ->
                                FilterChip(
                                    selected = durationMins.roundToInt() == mins,
                                    onClick = { durationMins = mins.toFloat() },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Custom Timer: ${durationMins.roundToInt()} minutes",
                            fontFamily = JetBrainsMonoFontFamily,
                            color = edu.accentCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = durationMins,
                            onValueChange = { durationMins = it },
                            valueRange = 5f..180f,
                            steps = 34
                        )
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Subject Focus", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            subjects.forEach { subj ->
                                FilterChip(
                                    selected = selectedSubject == subj,
                                    onClick = { selectedSubject = subj },
                                    label = { Text(subj) }
                                )
                            }
                        }
                    }
                }
                item {
                    GradientButton(
                        text = "Begin Exam (${durationMins.roundToInt()} mins)",
                        icon = Icons.Default.Timer,
                        onClick = { onStartExam(defaultTitle, selectedSubject, durationMins.roundToInt()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_exam_button")
                    )
                }
            }
        }
        return
    }

    // 2. Result Summary View after submission
    if (examState.isSubmitted) {
        val result = examState.lastResult
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PillTag(result?.mode ?: "Submitted", edu.success)
                        Spacer(Modifier.height(12.dp))
                        CircularProgressRing(
                            progress = ((result?.scorePercent ?: 0) / 100f),
                            size = 112.dp,
                            strokeWidth = 11.dp,
                            centerTitle = "${result?.scorePercent ?: 0}%",
                            centerSubtitle = "SCORE"
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(result?.paperTitle ?: examState.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        val mins = (result?.timeTakenSeconds ?: 0) / 60
                        val secs = (result?.timeTakenSeconds ?: 0) % 60
                        Text(
                            "Time taken: ${mins}m ${secs}s • Attempted: ${result?.attempted ?: 0}/${result?.totalQuestions ?: 0}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Correct", style = MaterialTheme.typography.labelMedium, color = edu.success)
                        Text("${result?.correct ?: 0}", fontFamily = JetBrainsMonoFontFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = edu.success)
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Wrong", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        Text("${result?.wrong ?: 0}", fontFamily = JetBrainsMonoFontFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Reviewed", style = MaterialTheme.typography.labelMedium, color = NeonPurple)
                        Text("${result?.markedForReview ?: 0}", fontFamily = JetBrainsMonoFontFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NeonPurple)
                    }
                }
            }
            item {
                Text("Answer Review", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            examState.questions.forEachIndexed { idx, q ->
                item(key = q.id) {
                    val userAns = examState.selectedAnswers[q.id].orEmpty()
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Q${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Your answer: ${if (userAns.isBlank()) "Unanswered" else userAns.replace("|", ", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (userAns.equals(q.correctAnswer, ignoreCase = true)) edu.success else edu.warning
                        )
                        Text("Correct: ${q.correctAnswer.replace("|", ", ")}", style = MaterialTheme.typography.bodySmall, color = edu.success)
                        Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                GradientButton(
                    text = "Done & Return",
                    onClick = onResetAndBack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    // 3. Active Timed Examination View
    val currentQ = examState.questions.getOrNull(examState.currentIndex)
    if (currentQ == null) {
        onResetAndBack()
        return
    }

    val h = examState.remainingSeconds / 3600
    val m = (examState.remainingSeconds % 3600) / 60
    val s = examState.remainingSeconds % 60
    val clockStr = if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    val isUrgent = examState.remainingSeconds <= 120
    val qType = QuestionType.entries.firstOrNull { it.name == currentQ.questionType } ?: QuestionType.MCQ
    val options = remember(currentQ.optionsCsv) {
        currentQ.optionsCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val currentAnswer = examState.selectedAnswers[currentQ.id].orEmpty()
    val isMarked = currentQ.id in examState.markedForReview

    Column(modifier = modifier.fillMaxSize()) {
        // Timer Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { showSubmitConfirm = true }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit exam", tint = MaterialTheme.colorScheme.onBackground)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = (if (isUrgent) MaterialTheme.colorScheme.error else ElectricBlue).copy(alpha = 0.2f),
                border = BorderStroke(1.dp, if (isUrgent) MaterialTheme.colorScheme.error else CyanGlow)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Timer, null, tint = if (isUrgent) MaterialTheme.colorScheme.error else CyanGlow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = clockStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("exam_countdown_timer")
                    )
                }
            }
            IconButton(onClick = { showPalette = true }, modifier = Modifier.testTag("open_palette_button")) {
                Icon(Icons.Default.GridView, contentDescription = "Open Question Palette", tint = edu.accentCyan)
            }
        }

        LinearProgressIndicator(
            progress = { (examState.currentIndex + 1f) / examState.questions.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = edu.accentCyan,
            trackColor = edu.glassBorder
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Question ${examState.currentIndex + 1} of ${examState.questions.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillTag(qType.shortLabel, ElectricBlue)
                        DifficultyBadge(currentQ.difficulty)
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${currentQ.subject} • ${currentQ.chapter} • ${currentQ.marks} Mark(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = currentQ.prompt,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))

                    if (qType == QuestionType.MSQ && options.isNotEmpty()) {
                        val selectedSet = currentAnswer.split("|").filter { it.isNotBlank() }.toSet()
                        options.forEach { opt ->
                            val checked = opt in selectedSet
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        val next = if (checked) selectedSet - opt else selectedSet + opt
                                        onSelectAnswer(currentQ.id, next.joinToString("|"))
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) ElectricBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (checked) ElectricBlue else edu.glassBorder)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(opt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    } else if (options.isNotEmpty()) {
                        options.forEach { opt ->
                            val selected = currentAnswer == opt
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .heightIn(min = 48.dp)
                                    .clickable { onSelectAnswer(currentQ.id, opt) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (selected) ElectricBlue else edu.glassBorder)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    RadioButton(selected = selected, onClick = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(opt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = currentAnswer,
                            onValueChange = { onSelectAnswer(currentQ.id, it) },
                            label = { Text("Enter your answer") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleReview(currentQ.id) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mark_review_button")
                    ) {
                        Icon(Icons.Default.Flag, null, tint = if (isMarked) NeonPurple else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isMarked) "Marked" else "Mark for Review")
                    }
                    OutlinedButton(
                        onClick = { showSubmitConfirm = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("submit_exam_button")
                    ) {
                        Text("Submit")
                    }
                }
            }
        }

        // Bottom Prev / Save & Next navigation
        Surface(
            color = edu.glassFill,
            border = BorderStroke(1.dp, edu.glassBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onJumpToQuestion(examState.currentIndex - 1) },
                    enabled = examState.currentIndex > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Previous")
                }
                GradientButton(
                    text = if (examState.currentIndex < examState.questions.lastIndex) "Save & Next" else "Finish Exam",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = {
                        if (examState.currentIndex < examState.questions.lastIndex) {
                            onJumpToQuestion(examState.currentIndex + 1)
                        } else {
                            showSubmitConfirm = true
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("save_and_next_button")
                )
            }
        }
    }

    if (showPalette) {
        ModalBottomSheet(onDismissRequest = { showPalette = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Question Palette", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Answered: ${examState.selectedAnswers.size} • Unanswered: ${examState.questions.size - examState.selectedAnswers.size} • Review: ${examState.markedForReview.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    examState.questions.forEachIndexed { idx, q ->
                        val answered = !examState.selectedAnswers[q.id].isNullOrBlank()
                        val marked = q.id in examState.markedForReview
                        val bg = when {
                            marked -> NeonPurple
                            answered -> edu.success
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .clickable {
                                    onJumpToQuestion(idx)
                                    showPalette = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (answered || marked) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Examination?") },
            text = {
                Text("You answered ${examState.selectedAnswers.size} of ${examState.questions.size} questions with ${examState.markedForReview.size} marked for review.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showSubmitConfirm = false
                    onSubmitExam()
                }) { Text("Submit Now") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Keep Working") }
            }
        )
    }
}
