package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.QuestionEntity
import com.example.data.model.SamplePaperEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple

@Composable
fun PyqAndPapersScreen(
    initialTab: Int,
    papers: List<SamplePaperEntity>,
    questions: List<QuestionEntity>,
    onBack: () -> Unit,
    onToggleDownload: (SamplePaperEntity) -> Unit,
    onStartPaperExam: (SamplePaperEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var selectedBoard by remember { mutableStateOf("All") }
    var inspectedPaper by remember { mutableStateOf<SamplePaperEntity?>(null) }

    val boards = listOf("All", "CBSE", "ICSE", "State Board")
    val filteredPapers = papers.filter { p ->
        val matchesTab = if (selectedTab == 0) p.isPyqPaper else !p.isPyqPaper
        val matchesBoard = selectedBoard == "All" || p.board == selectedBoard
        matchesTab && matchesBoard
    }
    val pyqQuestions = questions.filter { it.isPyq }
    val repeatedCount = pyqQuestions.count { it.isRepeated }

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
                    text = if (selectedTab == 0) "PYQ Vault" else "Sample Papers",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Board papers, marking schemes & full-length mock tests",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("PYQ Papers") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Sample Papers") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(boards) { b ->
                        FilterChip(
                            selected = selectedBoard == b,
                            onClick = { selectedBoard = b },
                            label = { Text(b) }
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Repeat, contentDescription = null, tint = edu.streakGold, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Important PYQ Analysis", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    "${pyqQuestions.size} board questions indexed • $repeatedCount frequently repeated concepts highlighted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            items(filteredPapers, key = { it.id }) { paper ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillTag(paper.board, ElectricBlue)
                        PillTag("${paper.year}", NeonPurple)
                        PillTag("Class ${paper.gradeClass}", CyanGlow)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(paper.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${paper.subject} • ${paper.durationMinutes} mins • ${paper.totalMarks} marks • ${paper.patternLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Marking Scheme: ${paper.markingScheme}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleDownload(paper) }) {
                            Icon(
                                imageVector = if (paper.isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                contentDescription = if (paper.isDownloaded) "Downloaded offline" else "Download PDF",
                                tint = if (paper.isDownloaded) edu.success else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = { inspectedPaper = paper },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Key, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Answer Key")
                        }
                        GradientButton(
                            text = "Attempt Mock",
                            icon = Icons.Default.PlayArrow,
                            onClick = { onStartPaperExam(paper) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    Text(
                        "Frequently Repeated Board Questions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(pyqQuestions.filter { it.isRepeated }) { q ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillTag("Repeated PYQ", edu.streakGold)
                            if (q.yearTag.isNotBlank()) PillTag(q.yearTag, NeonPurple)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(q.prompt, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("Solution: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    inspectedPaper?.let { p ->
        AlertDialog(
            onDismissRequest = { inspectedPaper = null },
            title = { Text("Answer Key & Solutions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(p.title, style = MaterialTheme.typography.titleSmall)
                    Text("Official Marking Scheme:\n${p.markingScheme}", style = MaterialTheme.typography.bodySmall)
                    Text("Verified Key Summary:\n${p.answerKeySummary}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = p
                    inspectedPaper = null
                    onStartPaperExam(target)
                }) { Text("Take Timed Test") }
            },
            dismissButton = {
                TextButton(onClick = { inspectedPaper = null }) { Text("Close") }
            }
        )
    }
}
