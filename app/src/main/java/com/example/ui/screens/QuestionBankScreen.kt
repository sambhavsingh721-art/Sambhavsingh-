package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionEntity
import com.example.data.model.QuestionType
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple

@Composable
fun QuestionBankScreen(
    questions: List<QuestionEntity>,
    onToggleBookmark: (QuestionEntity) -> Unit,
    onRecordAttempt: (QuestionEntity, Boolean) -> Unit,
    onLaunchTimedMock: (String) -> Unit,
    hasMore: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedSubject by remember { mutableStateOf("All") }
    var selectedType by remember { mutableStateOf("All") }
    var selectedDifficulty by remember { mutableStateOf("All") }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var onlyWrong by remember { mutableStateOf(false) }

    val subjects = remember(questions) { listOf("All") + questions.map { it.subject }.distinct().sorted() }
    val types = remember { listOf("All") + QuestionType.entries.map { it.name } }
    val difficulties = remember { listOf("All") + DifficultyLevel.entries.map { it.name } }

    val filtered = remember(questions, selectedSubject, selectedType, selectedDifficulty, onlyBookmarked, onlyWrong) {
        questions.filter { q ->
            (selectedSubject == "All" || q.subject == selectedSubject) &&
                (selectedType == "All" || q.questionType == selectedType) &&
                (selectedDifficulty == "All" || q.difficulty == selectedDifficulty) &&
                (!onlyBookmarked || q.isBookmarked) &&
                (!onlyWrong || q.lastWrong)
        }
    }

    val pickedSingle = remember { mutableStateMapOf<Int, String>() }
    val pickedMulti = remember { mutableStateMapOf<Int, Set<String>>() }
    val textDrafts = remember { mutableStateMapOf<Int, String>() }
    val revealedMap = remember { mutableStateMapOf<Int, Boolean>() }
    val hintMap = remember { mutableStateMapOf<Int, Boolean>() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("question_bank_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Question Bank",
                subtitle = "${filtered.size} chapter-wise questions • All 10 exam types",
                actionLabel = "Timed Mock",
                onActionClick = { onLaunchTimedMock(selectedSubject) }
            )
        }

        // Quick toggles
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = onlyBookmarked,
                        onClick = { onlyBookmarked = !onlyBookmarked },
                        label = { Text("Bookmarked") },
                        leadingIcon = { Icon(Icons.Default.Bookmark, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("filter_bookmarked_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = onlyWrong,
                        onClick = { onlyWrong = !onlyWrong },
                        label = { Text("Practice Wrong (${questions.count { it.lastWrong }})") },
                        leadingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("filter_wrong_chip")
                    )
                }
                items(difficulties) { diff ->
                    FilterChip(
                        selected = selectedDifficulty == diff,
                        onClick = { selectedDifficulty = diff },
                        label = { Text(diff.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        // Subjects
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjects) { subject ->
                    FilterChip(
                        selected = selectedSubject == subject,
                        onClick = { selectedSubject = subject },
                        label = { Text(subject) }
                    )
                }
            }
        }

        // All 10 question types
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types) { t ->
                    val label = if (t == "All") "All Types" else QuestionType.entries.firstOrNull { it.name == t }?.shortLabel ?: t
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No questions match these filters yet.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Clear a filter or add new questions from the Admin/Teacher Panel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = {
                        selectedSubject = "All"
                        selectedType = "All"
                        selectedDifficulty = "All"
                        onlyBookmarked = false
                        onlyWrong = false
                    }) {
                        Text("Reset Filters")
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { q ->
            val qType = QuestionType.entries.firstOrNull { it.name == q.questionType } ?: QuestionType.MCQ
            val options = remember(q.optionsCsv) {
                q.optionsCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }
            }
            val isRevealed = revealedMap[q.id] == true
            val showHint = hintMap[q.id] == true

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shapeRadius = 20.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PillTag(label = qType.shortLabel, color = ElectricBlue)
                        DifficultyBadge(q.difficulty)
                        if (q.isPyq) PillTag(label = "PYQ ${q.yearTag}".trim(), color = NeonPurple)
                        if (q.isRepeated) PillTag(label = "Repeated", color = edu.streakGold)
                    }
                    IconButton(
                        onClick = { onToggleBookmark(q) },
                        modifier = Modifier.testTag("bookmark_q_${q.id}")
                    ) {
                        Icon(
                            imageVector = if (q.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark question",
                            tint = if (q.isBookmarked) edu.streakGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "${q.subject} • ${q.chapter} • Class ${q.gradeClass} (${q.board}) • ${q.marks}M",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = q.prompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))

                // Interactive input according to type
                when {
                    qType == QuestionType.MSQ && options.isNotEmpty() -> {
                        val selectedSet = pickedMulti[q.id] ?: emptySet()
                        options.forEach { opt ->
                            val checked = opt in selectedSet
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable(enabled = !isRevealed) {
                                        pickedMulti[q.id] = if (checked) selectedSet - opt else selectedSet + opt
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) ElectricBlue.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (checked) ElectricBlue else edu.glassBorder)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(opt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    options.isNotEmpty() -> {
                        val selectedOpt = pickedSingle[q.id]
                        options.forEach { opt ->
                            val isSelected = selectedOpt == opt
                            val isCorrectOpt = isRevealed && opt.equals(q.correctAnswer, ignoreCase = true)
                            val isWrongPick = isRevealed && isSelected && !isCorrectOpt
                            val borderColor = when {
                                isCorrectOpt -> edu.success
                                isWrongPick -> MaterialTheme.colorScheme.error
                                isSelected -> ElectricBlue
                                else -> edu.glassBorder
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .heightIn(min = 48.dp)
                                    .clickable(enabled = !isRevealed) { pickedSingle[q.id] = opt },
                                shape = RoundedCornerShape(12.dp),
                                color = borderColor.copy(alpha = if (isCorrectOpt || isWrongPick || isSelected) 0.16f else 0.05f),
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    RadioButton(selected = isSelected, onClick = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(opt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    else -> {
                        OutlinedTextField(
                            value = textDrafts[q.id] ?: "",
                            onValueChange = { textDrafts[q.id] = it },
                            label = { Text("Write your answer here") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = if (qType == QuestionType.LONG) 3 else 1,
                            enabled = !isRevealed
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Action Buttons: Hint + Check / Practice Again
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { hintMap[q.id] = !showHint },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Lightbulb, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hint")
                    }
                    if (!isRevealed) {
                        GradientButton(
                            text = "Check Answer",
                            icon = Icons.Default.CheckCircle,
                            onClick = {
                                val correct = when {
                                    qType == QuestionType.MSQ -> {
                                        val pickedSet = pickedMulti[q.id] ?: emptySet()
                                        pickedSet == q.correctAnswer.split("|").map { it.trim() }.toSet()
                                    }
                                    options.isNotEmpty() -> {
                                        pickedSingle[q.id]?.equals(q.correctAnswer, ignoreCase = true) == true
                                    }
                                    else -> {
                                        val draft = textDrafts[q.id].orEmpty().trim()
                                        draft.isNotEmpty() && (
                                            q.correctAnswer.contains(draft, ignoreCase = true) ||
                                                draft.length >= 12
                                            )
                                    }
                                }
                                revealedMap[q.id] = true
                                onRecordAttempt(q, correct)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("check_answer_${q.id}")
                        )
                    } else {
                        OutlinedButton(
                            onClick = {
                                revealedMap[q.id] = false
                                pickedSingle.remove(q.id)
                                pickedMulti.remove(q.id)
                                textDrafts.remove(q.id)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Practice Again")
                        }
                    }
                }

                AnimatedVisibility(visible = showHint && !isRevealed) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = edu.warning.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Hint: ${q.hint}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = isRevealed) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = edu.success.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, edu.success.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Correct Answer: ${q.correctAnswer.replace("|", ", ")}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = edu.success
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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
                        .testTag("load_more_questions_button")
                ) {
                    Text(if (isLoadingMore) "Loading more…" else "Load More Questions")
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            GradientButton(
                text = "Start Timed Exam Simulator",
                icon = Icons.Default.Timer,
                onClick = { onLaunchTimedMock(selectedSubject) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}
