package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChapterAccuracy
import com.example.data.model.NoteCategory
import com.example.data.model.QuestionEntity
import com.example.data.model.StudyNoteEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet

@Composable
fun SmartRevisionScreen(
    questions: List<QuestionEntity>,
    notes: List<StudyNoteEntity>,
    chapterAccuracies: List<ChapterAccuracy>,
    onStartQuickRevisionTest: (title: String, pool: List<QuestionEntity>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val weakChapters = remember(chapterAccuracies) { chapterAccuracies.filter { it.attempts > 0 && it.accuracy < 70 } }
    val wrongQuestions = remember(questions) { questions.filter { it.lastWrong } }
    val bookmarkedQuestions = remember(questions) { questions.filter { it.isBookmarked } }
    val formulaNotes = remember(notes) { notes.filter { it.noteType == NoteCategory.FORMULA.name } }
    val definitionNotes = remember(notes) { notes.filter { it.noteType == NoteCategory.DEFINITION.name } }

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
                Text("Smart Revision Mode", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Targeted drills from your real progress", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Focus") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Mistakes & Saved") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Formulas & Terms") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CyanGlow.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Psychology, null, tint = edu.accentCyan)
                                Text("Personalized Revision Plan", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.height(6.dp))
                            val rec = buildString {
                                if (wrongQuestions.isNotEmpty()) append("• Retry ${wrongQuestions.size} previously incorrect question(s) first to close knowledge gaps.\n")
                                if (weakChapters.isNotEmpty()) append("• Focus on ${weakChapters.first().chapter} (${weakChapters.first().accuracy}% accuracy).\n")
                                if (bookmarkedQuestions.isNotEmpty()) append("• Review ${bookmarkedQuestions.size} bookmarked question(s) before your next mock.\n")
                                if (wrongQuestions.isEmpty() && weakChapters.isEmpty()) {
                                    append("• Practice questions in the Question Bank or Daily Quiz so Smart Revision can pinpoint weak chapters from your real attempts.")
                                }
                            }.trim()
                            Text(rec, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            val quickPool = (wrongQuestions + bookmarkedQuestions).distinctBy { it.docId.ifEmpty { it.id.toString() } }
                                .ifEmpty { questions.take(10) }
                            GradientButton(
                                text = "Launch Quick Revision Test (${quickPool.size} Qs)",
                                icon = Icons.Default.PlayArrow,
                                enabled = quickPool.isNotEmpty(),
                                onClick = { onStartQuickRevisionTest("Smart Revision Drill", quickPool) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("launch_smart_revision_test")
                            )
                        }
                    }

                    item {
                        SectionHeader(title = "Weak Chapters", subtitle = "Chapters below 70% accuracy from your attempts")
                    }
                    if (weakChapters.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No weak chapters flagged from your real attempts yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(weakChapters, key = { it.chapter }) { ch ->
                            val chQuestions = questions.filter { it.chapter == ch.chapter }
                            GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ch.chapter, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${ch.subject} • ${ch.attempts} attempts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${ch.accuracy}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                }
                                if (chQuestions.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    GradientButton(
                                        text = "Revise ${ch.chapter}",
                                        icon = Icons.Default.Replay,
                                        onClick = { onStartQuickRevisionTest("Revision: ${ch.chapter}", chQuestions) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        SectionHeader(title = "Previously Incorrect (${wrongQuestions.size})", subtitle = "Retry mistakes to turn them into strengths")
                    }
                    if (wrongQuestions.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No incorrect questions pending review!", style = MaterialTheme.typography.bodySmall, color = edu.success)
                            }
                        }
                    } else {
                        items(wrongQuestions, key = { "w_${it.docId.ifEmpty { it.id.toString() }}" }) { q ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillTag(q.subject, ElectricBlue)
                                    PillTag("Missed Earlier", MaterialTheme.colorScheme.error)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(q.prompt, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text("Solution: ${q.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = edu.success)
                                Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Bookmarked Questions (${bookmarkedQuestions.size})", subtitle = "Your saved high-priority questions")
                    }
                    if (bookmarkedQuestions.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Bookmark important questions in Question Bank to revise them here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(bookmarkedQuestions, key = { "b_${it.docId.ifEmpty { it.id.toString() }}" }) { q ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Bookmark, null, tint = edu.streakGold, modifier = Modifier.size(16.dp))
                                    PillTag(q.chapter, CyanGlow)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(q.prompt, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text("Answer: ${q.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = edu.success)
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        SectionHeader(title = "Important Formulas (${formulaNotes.size})", subtitle = "Formula sheets synced from Library")
                    }
                    if (formulaNotes.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No formula sheets published yet in Cloud Library.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(formulaNotes, key = { "f_${it.docId.ifEmpty { it.id.toString() }}" }) { note ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Lightbulb, null, tint = edu.streakGold, modifier = Modifier.size(18.dp))
                                    PillTag(note.subject, NeonPurple)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(note.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(note.contentBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Important Definitions (${definitionNotes.size})", subtitle = "Key board keywords and definitions")
                    }
                    if (definitionNotes.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No definition sheets published yet in Cloud Library.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(definitionNotes, key = { "d_${it.docId.ifEmpty { it.id.toString() }}" }) { note ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                                PillTag(note.chapter, VibrantViolet)
                                Spacer(Modifier.height(4.dp))
                                Text(note.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(note.contentBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
