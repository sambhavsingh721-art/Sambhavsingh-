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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.example.data.model.FirestoreDailyQuizEntry
import com.example.data.model.QuestionEntity
import com.example.data.model.StudentProfileEntity
import com.example.ui.components.CircularProgressRing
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
fun DailyQuizScreen(
    allQuestions: List<QuestionEntity>,
    leaderboardEntries: List<FirestoreDailyQuizEntry>,
    profile: StudentProfileEntity,
    todayDateKey: String,
    currentUserId: String,
    onQuizCompleted: (score: Int, total: Int, timeTakenSeconds: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    // Deterministically select up to 10 daily questions based on dateKey
    val quizQuestions = remember(allQuestions, todayDateKey) {
        if (allQuestions.isEmpty()) emptyList()
        else {
            val seed = todayDateKey.hashCode().toLong()
            allQuestions.shuffled(java.util.Random(seed)).take(10)
        }
    }

    var quizStarted by remember { mutableStateOf(false) }
    var quizFinished by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val totalDurationSeconds = (quizQuestions.size * 60).coerceAtLeast(60)
    var remainingSeconds by remember(totalDurationSeconds) { mutableIntStateOf(totalDurationSeconds) }
    val answers = remember { mutableStateMapOf<Int, String>() }
    var finalScore by remember { mutableIntStateOf(0) }

    fun finishQuiz() {
        if (quizFinished || quizQuestions.isEmpty()) return
        var score = 0
        quizQuestions.forEach { q ->
            val picked = answers[q.id].orEmpty().trim()
            val match = picked.equals(q.correctAnswer.trim(), ignoreCase = true) ||
                (q.correctAnswer.contains("|") && picked.split("|").toSet() == q.correctAnswer.split("|").toSet())
            if (picked.isNotEmpty() && match) score++
        }
        finalScore = score
        quizFinished = true
        quizStarted = false
        val elapsed = (totalDurationSeconds - remainingSeconds).coerceAtLeast(1)
        onQuizCompleted(score, quizQuestions.size, elapsed)
    }

    LaunchedEffect(quizStarted, quizFinished) {
        while (quizStarted && !quizFinished && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds <= 0) {
                finishQuiz()
            }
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
            Column(modifier = Modifier.weight(1f)) {
                Text("Daily Quiz Challenge", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Date: $todayDateKey • Streak: ${profile.streakDays} days", style = MaterialTheme.typography.bodySmall, color = edu.accentCyan)
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Today's Quiz") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Daily Leaderboard") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (quizQuestions.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Question bank is empty", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Ask an admin to seed or upload questions in Admin & Teacher Panel to unlock today's 10-question challenge.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (!quizStarted && !quizFinished) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CyanGlow.copy(alpha = 0.45f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag("${quizQuestions.size} Questions", CyanGlow)
                                PillTag("${totalDurationSeconds / 60} Min Timer", VibrantViolet)
                                PillTag("+XP Rewards", edu.streakGold)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Ready for today's challenge?", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Answer ${quizQuestions.size} daily questions before time runs out. Earn +5 XP per correct answer plus +50 XP completion bonus and rank on today's leaderboard.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            GradientButton(
                                text = "Start Daily Quiz",
                                icon = Icons.Default.Timer,
                                onClick = {
                                    answers.clear()
                                    currentIndex = 0
                                    remainingSeconds = totalDurationSeconds
                                    quizFinished = false
                                    quizStarted = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_daily_quiz_button")
                            )
                        }
                    }
                } else if (quizStarted) {
                    val q = quizQuestions[currentIndex]
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Question ${currentIndex + 1} / ${quizQuestions.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                PillTag(
                                    label = String.format("%02d:%02d", mins, secs),
                                    color = if (remainingSeconds <= 30) MaterialTheme.colorScheme.error else edu.accentCyan
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (currentIndex + 1).toFloat() / quizQuestions.size },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = edu.accentCyan,
                                trackColor = edu.glassBorder
                            )
                        }
                    }

                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(q.subject, ElectricBlue)
                                PillTag(q.chapter, NeonPurple)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(q.prompt, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(12.dp))
                            val options = q.optionsCsv.split("|").filter { it.isNotBlank() }
                            if (options.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    options.forEach { opt ->
                                        val isPicked = answers[q.id] == opt
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isPicked) ElectricBlue.copy(alpha = 0.24f) else edu.glassFill,
                                            border = BorderStroke(1.dp, if (isPicked) CyanGlow else edu.glassBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { answers[q.id] = opt }
                                        ) {
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = answers[q.id].orEmpty(),
                                    onValueChange = { answers[q.id] = it },
                                    label = { Text("Type your answer") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (currentIndex > 0) {
                                    GradientButton(
                                        text = "Prev",
                                        onClick = { currentIndex-- },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (currentIndex < quizQuestions.lastIndex) {
                                    GradientButton(
                                        text = "Next",
                                        onClick = { currentIndex++ },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    GradientButton(
                                        text = "Submit Quiz",
                                        icon = Icons.Default.CheckCircle,
                                        onClick = { finishQuiz() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("submit_daily_quiz_button")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Instant Results + Detailed Explanations
                    val pct = ((finalScore.toFloat() / quizQuestions.size) * 100).toInt()
                    val xpEarned = 50 + (finalScore * 5)
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = edu.success.copy(alpha = 0.5f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressRing(
                                    progress = finalScore.toFloat() / quizQuestions.size,
                                    size = 86.dp,
                                    strokeWidth = 9.dp,
                                    centerTitle = "$pct%",
                                    centerSubtitle = "$finalScore/${quizQuestions.size}"
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Daily Quiz Complete!", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PillTag("+$xpEarned XP", edu.streakGold)
                                        PillTag("${profile.streakDays}d Streak", CyanGlow)
                                    }
                                    Text("Score synced to today's leaderboard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            GradientButton(
                                text = "View Today's Leaderboard",
                                icon = Icons.Default.EmojiEvents,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        Text("Detailed Explanations", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    }
                    itemsIndexed(quizQuestions, key = { _, q -> q.docId.ifEmpty { q.id.toString() } }) { idx, q ->
                        val picked = answers[q.id].orEmpty().trim()
                        val isCorrect = picked.equals(q.correctAnswer.trim(), ignoreCase = true) ||
                            (q.correctAnswer.contains("|") && picked.split("|").toSet() == q.correctAnswer.split("|").toSet())
                        GlassCard(modifier = Modifier.fillMaxWidth(), shapeRadius = 16.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Default.CheckCircle else Icons.Default.Close,
                                    contentDescription = if (isCorrect) "Correct" else "Incorrect",
                                    tint = if (isCorrect) edu.success else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Q${idx + 1}: ${q.subject}", style = MaterialTheme.typography.labelLarge, color = edu.accentCyan)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(q.prompt, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text("Answer: ${q.correctAnswer}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = edu.success)
                            Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (leaderboardEntries.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, null, tint = edu.streakGold, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "No daily quiz submissions recorded yet for $todayDateKey. Complete today's quiz to appear first on the real leaderboard!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(leaderboardEntries, key = { _, e -> e.id }) { idx, entry ->
                        val isMe = entry.userId == currentUserId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMe) ElectricBlue.copy(alpha = 0.22f) else edu.glassFill,
                            border = BorderStroke(1.dp, if (isMe) CyanGlow else edu.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(if (idx < 3) listOf(edu.streakGold, NeonPurple) else listOf(ElectricBlue, VibrantViolet))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${idx + 1}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.displayName + if (isMe) " (You)" else "", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${entry.score}/${entry.totalQuestions} • ${entry.timeTakenSeconds}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                PillTag("${entry.scorePercent}%", if (entry.scorePercent >= 80) edu.success else CyanGlow)
                            }
                        }
                    }
                }
            }
        }
    }
}
