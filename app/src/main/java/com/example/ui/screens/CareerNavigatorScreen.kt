package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CareerCatalogData
import com.example.data.model.CareerOption
import com.example.data.model.CareerStream
import com.example.data.model.FirestoreCareerProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VibrantViolet

@Composable
fun CareerNavigatorScreen(
    gradeClass: Int,
    careerProfile: FirestoreCareerProfile?,
    onSaveCareerProfile: (FirestoreCareerProfile) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var streamFilter by remember { mutableStateOf<CareerStream?>(null) }
    var activeCareer by remember { mutableStateOf<CareerOption?>(null) }
    val quizAnswers = remember { mutableStateMapOf<String, CareerStream>() }
    val savedIds = careerProfile?.savedCareerIds.orEmpty().toSet()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("career_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column {
                Text("Career Navigator", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Class 9–12 stream guidance, exams, colleges & roadmaps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Streams & Careers") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Career Quiz") })
        }

        if (selectedTab == 0) {
            val filtered = remember(streamFilter) {
                if (streamFilter == null) CareerCatalogData.options
                else CareerCatalogData.options.filter { it.stream == streamFilter }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(ElectricBlue, VibrantViolet)))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Explore, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Text("Class $gradeClass Planning Guide", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                            Text(
                                text = if (gradeClass <= 10) "Explore Science (PCM/PCB), Commerce & Arts before picking Class 11 subjects."
                                else "Compare entrance exams, top colleges, and degree roadmaps aligned to your stream.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE0E7FF)
                            )
                            careerProfile?.let { cp ->
                                val rec = CareerStream.entries.firstOrNull { it.name == cp.recommendedStream }
                                if (rec != null) {
                                    PillTag("Quiz Match: ${rec.label}", Color.White)
                                }
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = streamFilter == null,
                                onClick = { streamFilter = null },
                                label = { Text("All Streams") }
                            )
                        }
                        items(CareerStream.entries) { stream ->
                            FilterChip(
                                selected = streamFilter == stream,
                                onClick = { streamFilter = stream },
                                label = { Text(stream.shortLabel) }
                            )
                        }
                    }
                }

                // Stream overview guidance card
                item {
                    val activeStream = streamFilter ?: CareerStream.SCIENCE_PCM
                    GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 18.dp) {
                        Text(activeStream.label, style = MaterialTheme.typography.titleMedium, color = edu.accentCyan)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            CareerCatalogData.streamGuides[activeStream].orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(filtered, key = { it.id }) { career ->
                    val isSaved = career.id in savedIds
                    val streamColor = when (career.stream) {
                        CareerStream.SCIENCE_PCM -> ElectricBlue
                        CareerStream.SCIENCE_PCB -> edu.success
                        CareerStream.COMMERCE -> edu.streakGold
                        CareerStream.ARTS -> NeonPurple
                    }
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("career_card_${career.id}"),
                        onClick = { activeCareer = career },
                        borderColor = if (isSaved) CyanGlow.copy(alpha = 0.6f) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillTag(career.stream.shortLabel, streamColor)
                            IconButton(
                                onClick = {
                                    val nextSaved = if (isSaved) savedIds - career.id else savedIds + career.id
                                    val base = careerProfile ?: FirestoreCareerProfile()
                                    onSaveCareerProfile(base.copy(savedCareerIds = nextSaved.toList()))
                                },
                                modifier = Modifier.testTag("save_career_${career.id}")
                            ) {
                                Icon(
                                    if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save career path",
                                    tint = if (isSaved) edu.streakGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(career.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(career.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(career.entranceExams.take(3)) { exam ->
                                PillTag(exam, CyanGlow)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Tap to view full roadmap, qualification & top colleges →", style = MaterialTheme.typography.labelMedium, color = edu.accentCyan)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Stream & Career Interest Quiz", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Answer 5 quick questions to discover your strongest stream fit among PCM, PCB, Commerce, and Arts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(CareerCatalogData.quizQuestions, key = { it.id }) { q ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(q.question, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            q.options.forEach { (text, stream) ->
                                val selected = quizAnswers[q.id] == stream
                                Surface(
                                    onClick = { quizAnswers[q.id] = stream },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricBlue.copy(alpha = 0.2f) else Color.Transparent,
                                    border = BorderStroke(1.dp, if (selected) CyanGlow else edu.glassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyanGlow, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    GradientButton(
                        text = "Calculate My Stream Fit (${quizAnswers.size}/${CareerCatalogData.quizQuestions.size})",
                        enabled = quizAnswers.size == CareerCatalogData.quizQuestions.size,
                        onClick = {
                            val result = CareerCatalogData.evaluateQuiz(quizAnswers.toMap())
                            onSaveCareerProfile(
                                result.copy(savedCareerIds = savedIds.toList())
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_career_quiz_button")
                    )
                }

                item {
                    AnimatedVisibility(visible = careerProfile != null && (careerProfile.pcmScore + careerProfile.pcbScore + careerProfile.commerceScore + careerProfile.artsScore) > 0) {
                        careerProfile?.let { cp ->
                            val rec = CareerStream.entries.firstOrNull { it.name == cp.recommendedStream } ?: CareerStream.SCIENCE_PCM
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CyanGlow.copy(alpha = 0.6f)) {
                                PillTag("Recommended Match", edu.success)
                                Spacer(Modifier.height(6.dp))
                                Text(rec.label, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(CareerCatalogData.streamGuides[rec].orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(10.dp))
                                listOf(
                                    "Science (PCM)" to cp.pcmScore,
                                    "Science (PCB)" to cp.pcbScore,
                                    "Commerce" to cp.commerceScore,
                                    "Arts & Humanities" to cp.artsScore
                                ).forEach { (label, pct) ->
                                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text("$pct%", fontFamily = JetBrainsMonoFontFamily, color = edu.accentCyan, style = MaterialTheme.typography.labelMedium)
                                        }
                                        LinearProgressIndicator(
                                            progress = { pct / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = ElectricBlue,
                                            trackColor = edu.glassBorder
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeCareer?.let { career ->
        AlertDialog(
            onDismissRequest = { activeCareer = null },
            icon = { Icon(Icons.Default.School, contentDescription = null) },
            title = { Text(career.title) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PillTag(career.stream.label, CyanGlow)
                        Spacer(Modifier.height(6.dp))
                        Text("Required Qualification", style = MaterialTheme.typography.labelLarge)
                        Text(career.requiredQualification, style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("Popular Courses", style = MaterialTheme.typography.labelLarge)
                        Text(career.degreeCourses.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("Entrance Exams", style = MaterialTheme.typography.labelLarge)
                        Text(career.entranceExams.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("Top Colleges", style = MaterialTheme.typography.labelLarge)
                        Text(career.topColleges.joinToString("\n• ", prefix = "• "), style = MaterialTheme.typography.bodySmall)
                    }
                    item {
                        Text("Step-by-Step Roadmap", style = MaterialTheme.typography.labelLarge)
                        career.roadmapSteps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        Text("Typical Early-Mid Career Hint: ${career.salaryRangeHint}", style = MaterialTheme.typography.labelMedium, color = edu.success)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeCareer = null }) { Text("Close") }
            }
        )
    }
}
