package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.NoteCategory
import com.example.data.model.StudyNoteEntity
import com.example.data.model.VideoLectureEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet
import kotlinx.coroutines.delay

@Composable
fun VideoAndNotesScreen(
    initialTab: Int,
    lectures: List<VideoLectureEntity>,
    notes: List<StudyNoteEntity>,
    onBack: () -> Unit,
    onUpdateLectureProgress: (VideoLectureEntity, Int) -> Unit,
    onToggleLectureNotesDownload: (VideoLectureEntity) -> Unit,
    onToggleNoteBookmark: (StudyNoteEntity) -> Unit,
    onToggleNoteDownload: (StudyNoteEntity) -> Unit,
    onOpenPyq: (() -> Unit)? = null,
    onOpenSamplePapers: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var activeLectureId by remember { mutableStateOf(lectures.firstOrNull()?.id) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var shortOnly by remember { mutableStateOf(false) }
    var noteCategoryFilter by remember { mutableStateOf("ALL") }
    var openNote by remember { mutableStateOf<StudyNoteEntity?>(null) }

    val activeLecture = lectures.firstOrNull { it.id == activeLectureId } ?: lectures.firstOrNull()

    // Simulated smooth playback timer scaled by playbackSpeed
    LaunchedEffect(isPlaying, activeLecture?.id, playbackSpeed) {
        while (isPlaying && activeLecture != null && activeLecture.progressPercent < 100) {
            delay((1200L / playbackSpeed).toLong().coerceAtLeast(300L))
            onUpdateLectureProgress(activeLecture, (activeLecture.progressPercent + 2).coerceAtMost(100))
        }
    }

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
                    text = if (selectedTab == 0) "Video Lectures" else "Digital Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (selectedTab == 0) "Playback speed controls & progress sync" else "Notes, NCERT solutions, formulas, mind maps, PYQs & PDFs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Video Lectures") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Notes & PDFs") })
        }

        if (selectedTab == 0) {
            val filteredLectures = lectures.filter { !shortOnly || it.isShortRevision }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Interactive Player Card
                activeLecture?.let { lec ->
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(156.dp)
                                    .background(Brush.linearGradient(listOf(Color(0xFF0F172A), ElectricBlue.copy(alpha = 0.7f), VibrantViolet))),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .clickable { isPlaying = !isPlaying },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause lecture" else "Play lecture",
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(lec.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${lec.teacherName} • ${lec.durationLabel}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDCE7FF))
                                }
                            }
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Progress: ${lec.progressPercent}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = edu.accentCyan
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Speed, null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${playbackSpeed}x", fontFamily = JetBrainsMonoFontFamily, color = NeonPurple, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Slider(
                                    value = lec.progressPercent.toFloat(),
                                    onValueChange = { onUpdateLectureProgress(lec, it.toInt()) },
                                    valueRange = 0f..100f
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                        FilterChip(
                                            selected = playbackSpeed == spd,
                                            onClick = { playbackSpeed = spd },
                                            label = { Text("${spd}x") }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Key Takeaways: ${lec.keyTakeaways}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !shortOnly, onClick = { shortOnly = false }, label = { Text("All Lectures") })
                        FilterChip(selected = shortOnly, onClick = { shortOnly = true }, label = { Text("Short Revisions") })
                    }
                }

                items(filteredLectures, key = { it.id }) { lec ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (lec.id == activeLecture?.id) CyanGlow else null,
                        onClick = { activeLectureId = lec.id }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(lec.subject, ElectricBlue)
                                PillTag(if (lec.isShortRevision) "Short Recap" else "Full Chapter", if (lec.isShortRevision) edu.warning else NeonPurple)
                            }
                            IconButton(onClick = { onToggleLectureNotesDownload(lec) }) {
                                Icon(
                                    if (lec.isNotesDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                    contentDescription = "Download lecture notes",
                                    tint = if (lec.isNotesDownloaded) edu.success else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(lec.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${lec.chapter} • ${lec.durationLabel} • ${lec.progressPercent}% watched", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { lec.progressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (lec.progressPercent == 100) edu.success else edu.accentCyan,
                            trackColor = edu.glassBorder
                        )
                    }
                }
            }
        } else {
            var searchQuery by remember { mutableStateOf("") }
            var subjectFilter by remember { mutableStateOf("All") }
            var bookmarkedOnly by remember { mutableStateOf(false) }
            val filteredNotes = remember(notes, noteCategoryFilter, subjectFilter, bookmarkedOnly, searchQuery) {
                notes.filter { n ->
                    val catOk = noteCategoryFilter == "ALL" || n.noteType == noteCategoryFilter
                    val subjOk = subjectFilter == "All" || n.subject.equals(subjectFilter, ignoreCase = true)
                    val bmOk = !bookmarkedOnly || n.isBookmarked
                    val q = searchQuery.trim()
                    val qOk = q.isEmpty() || n.title.contains(q, true) || n.chapter.contains(q, true) || n.subject.contains(q, true)
                    catOk && subjOk && bmOk && qOk
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onOpenPyq != null || onOpenSamplePapers != null) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            onOpenPyq?.let { openPyq ->
                                GlassCard(modifier = Modifier.weight(1f), shapeRadius = 16.dp, onClick = openPyq) {
                                    PillTag("PYQ Papers", VibrantViolet)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Previous Year Papers →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            onOpenSamplePapers?.let { openSample ->
                                GlassCard(modifier = Modifier.weight(1f), shapeRadius = 16.dp, onClick = openSample) {
                                    PillTag("Mock PDFs", CyanGlow)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Sample Papers →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                item {
                    androidx.compose.material3.OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search NCERT, formulas, mind maps, chapters…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = bookmarkedOnly,
                                onClick = { bookmarkedOnly = !bookmarkedOnly },
                                label = { Text("Saved (${notes.count { it.isBookmarked }})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = noteCategoryFilter == "ALL",
                                onClick = { noteCategoryFilter = "ALL" },
                                label = { Text("All PDFs") }
                            )
                        }
                        items(NoteCategory.entries) { cat ->
                            FilterChip(
                                selected = noteCategoryFilter == cat.name,
                                onClick = { noteCategoryFilter = cat.name },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("All", "Mathematics", "Physics", "Chemistry", "Biology")) { subj ->
                            FilterChip(
                                selected = subjectFilter == subj,
                                onClick = { subjectFilter = subj },
                                label = { Text(subj) }
                            )
                        }
                    }
                }

                items(filteredNotes, key = { it.id }) { note ->
                    val cat = NoteCategory.entries.firstOrNull { it.name == note.noteType } ?: NoteCategory.SHORT
                    val isHandwritten = cat == NoteCategory.HANDWRITTEN
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isHandwritten) edu.streakGold.copy(alpha = 0.55f) else null,
                        onClick = { openNote = note }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(cat.label, when (cat) {
                                    NoteCategory.FORMULA -> CyanGlow
                                    NoteCategory.MINDMAP -> NeonPurple
                                    NoteCategory.HANDWRITTEN -> edu.streakGold
                                    else -> ElectricBlue
                                })
                                PillTag(note.subject, edu.success)
                            }
                            Row {
                                IconButton(onClick = { onToggleNoteBookmark(note) }) {
                                    Icon(
                                        if (note.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Bookmark note",
                                        tint = if (note.isBookmarked) edu.streakGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleNoteDownload(note) }) {
                                    Icon(
                                        if (note.isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                                        contentDescription = "Download PDF offline",
                                        tint = if (note.isDownloaded) edu.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(note.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${note.chapter} • Class ${note.gradeClass}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(note.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isHandwritten) Color(0xFFFEF3C7).copy(alpha = if (edu.isDark) 0.12f else 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, edu.glassBorder)
                        ) {
                            Text(
                                text = note.contentBody.lines().take(3).joinToString("\n"),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    openNote?.let { note ->
        AlertDialog(
            onDismissRequest = { openNote = null },
            title = { Text(note.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${note.subject} • ${note.chapter} • Class ${note.gradeClass}", style = MaterialTheme.typography.labelMedium)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = note.contentBody,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onToggleNoteDownload(note)
                        openNote = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(if (note.isDownloaded) "Saved Offline ✓" else "Save Offline PDF") }
            },
            dismissButton = {
                TextButton(onClick = { openNote = null }) { Text("Close") }
            }
        )
    }
}
