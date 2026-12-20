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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ClassChatMessageEntity
import com.example.data.model.DifficultyLevel
import com.example.data.model.FirestoreCommunityReport
import com.example.data.model.FounderProfileUi
import com.example.data.model.LiveClassEntity
import com.example.data.model.ManagedUserEntity
import com.example.data.model.NoteCategory
import com.example.data.model.QuestionEntity
import com.example.data.model.QuestionType
import com.example.data.model.SamplePaperEntity
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudyNoteEntity
import com.example.data.model.UserRole
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.PillTag
import com.example.ui.components.StatMiniCard
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple

@Composable
fun AdminTeacherPanelScreen(
    profile: StudentProfileEntity,
    totalQuestions: Int,
    totalPapers: Int,
    totalClasses: Int,
    managedUsers: List<ManagedUserEntity>,
    pendingDoubts: List<ClassChatMessageEntity>,
    founders: List<FounderProfileUi> = emptyList(),
    communityReports: List<FirestoreCommunityReport> = emptyList(),
    isSeeding: Boolean = false,
    onSeedCatalog: () -> Unit = {},
    onSaveFounder: (FounderProfileUi) -> Unit = {},
    onPostAnnouncement: (String, String, String) -> Unit = { _, _, _ -> },
    onResolveReport: (String) -> Unit = {},
    onDeleteReportedPost: (String, String) -> Unit = { _, _ -> },
    onRoleSwitch: (UserRole) -> Unit,
    onUploadQuestion: (QuestionEntity) -> Unit,
    onUploadPaper: (SamplePaperEntity) -> Unit,
    onScheduleClass: (LiveClassEntity) -> Unit,
    onUploadNote: (StudyNoteEntity) -> Unit,
    onAnswerDoubt: (ClassChatMessageEntity, String) -> Unit,
    onAddManagedUser: (ManagedUserEntity) -> Unit,
    onDeleteManagedUser: (ManagedUserEntity) -> Unit,
    onLaunchCustomTest: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var selectedTab by remember { mutableIntStateOf(if (profile.roleName == UserRole.TEACHER.name) 1 else 0) }

    // Upload Question form state
    var qPrompt by remember { mutableStateOf("") }
    var qSubject by remember { mutableStateOf("Mathematics") }
    var qChapter by remember { mutableStateOf("Quadratic Equations") }
    var qOptions by remember { mutableStateOf("Option A|Option B|Option C|Option D") }
    var qAnswer by remember { mutableStateOf("Option A") }
    var qExplanation by remember { mutableStateOf("") }

    // Upload Note / Class / User form state
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var classTitle by remember { mutableStateOf("") }
    var classTime by remember { mutableStateOf("Friday • 5:30 PM") }
    var newUserName by remember { mutableStateOf("") }
    var newUserRole by remember { mutableStateOf("STUDENT") }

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
                Text("Admin & Teacher Studio", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Cloud Firestore role-based CMS & real-time studio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Role switcher bar
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Active Role:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
            UserRole.entries.forEach { role ->
                FilterChip(
                    selected = profile.roleName == role.name,
                    onClick = { onRoleSwitch(role) },
                    label = { Text(role.label) }
                )
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Admin") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Teacher") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Brand & Mod") })
        }

        if (selectedTab == 2) {
            AdminBrandAndModerationTab(
                founders = founders,
                reports = communityReports,
                onSaveFounder = onSaveFounder,
                onPostAnnouncement = onPostAnnouncement,
                onResolveReport = onResolveReport,
                onDeleteReportedPost = onDeleteReportedPost
            )
        } else if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniCard(Icons.Default.People, "Users", "${managedUsers.size}", CyanGlow, Modifier.weight(1f))
                            StatMiniCard(Icons.Default.School, "Questions", "$totalQuestions", ElectricBlue, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniCard(Icons.Default.UploadFile, "Papers/PYQ", "$totalPapers", NeonPurple, Modifier.weight(1f))
                            StatMiniCard(Icons.Default.Videocam, "Live Classes", "$totalClasses", edu.success, Modifier.weight(1f))
                        }
                    }
                }

                // One-tap Cloud Curriculum Seeder for Authorized Admins
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Initialize Cloud Curriculum", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Publish the starter Class 6–12 questions, PYQs, sample papers, notes, video lectures & live classes directly into Cloud Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = if (isSeeding) "Seeding Firestore…" else "Seed Sample Curriculum to Firestore",
                            icon = Icons.Default.CloudUpload,
                            enabled = !isSeeding,
                            onClick = onSeedCatalog,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seed_curriculum_button")
                        )
                    }
                }

                // Upload Question directly into Question Bank
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Upload Question to Bank", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = qPrompt, onValueChange = { qPrompt = it }, label = { Text("Question Prompt") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = qSubject, onValueChange = { qSubject = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = qChapter, onValueChange = { qChapter = it }, label = { Text("Chapter") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = qOptions, onValueChange = { qOptions = it }, label = { Text("Options (separated by |)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = qAnswer, onValueChange = { qAnswer = it }, label = { Text("Correct Answer") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = qExplanation, onValueChange = { qExplanation = it }, label = { Text("Detailed Solution") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Publish Question",
                            icon = Icons.Default.Add,
                            enabled = qPrompt.isNotBlank() && qAnswer.isNotBlank(),
                            onClick = {
                                onUploadQuestion(
                                    QuestionEntity(
                                        prompt = qPrompt.trim(),
                                        questionType = QuestionType.MCQ.name,
                                        subject = qSubject.trim().ifBlank { "Science" },
                                        chapter = qChapter.trim().ifBlank { "General" },
                                        gradeClass = profile.gradeClass,
                                        board = profile.board,
                                        difficulty = DifficultyLevel.MEDIUM.name,
                                        optionsCsv = qOptions.trim(),
                                        correctAnswer = qAnswer.trim(),
                                        explanation = qExplanation.trim().ifBlank { "Added by Admin Studio." },
                                        hint = "Review the core formula from $qChapter."
                                    )
                                )
                                qPrompt = ""
                                qExplanation = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_question_button")
                        )
                    }
                }

                // Quick Upload Sample Paper / PYQ
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Quick Upload PYQ / Sample Paper", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        GradientButton(
                            text = "Add CBSE Class ${profile.gradeClass} Model Paper",
                            icon = Icons.Default.UploadFile,
                            onClick = {
                                onUploadPaper(
                                    SamplePaperEntity(
                                        title = "Admin Model Paper • Class ${profile.gradeClass} $qSubject",
                                        board = profile.board,
                                        gradeClass = profile.gradeClass,
                                        subject = qSubject,
                                        year = 2026,
                                        durationMinutes = 180,
                                        totalMarks = 80,
                                        patternLabel = "Admin Published",
                                        markingScheme = "Standard step-wise CBSE marking guidelines.",
                                        answerKeySummary = "Auto-mapped to latest Question Bank solutions.",
                                        isPyqPaper = false
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Manage Students & Teachers
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Manage Students & Teachers", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("STUDENT", "TEACHER").forEach { r ->
                                FilterChip(selected = newUserRole == r, onClick = { newUserRole = r }, label = { Text(r) })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newUserName,
                                onValueChange = { newUserName = it },
                                label = { Text("Full Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GradientButton(
                                text = "Add",
                                enabled = newUserName.isNotBlank(),
                                onClick = {
                                    onAddManagedUser(
                                        ManagedUserEntity(
                                            name = newUserName.trim(),
                                            role = newUserRole,
                                            gradeOrDept = if (newUserRole == "TEACHER") qSubject else "Class ${profile.gradeClass}",
                                            board = profile.board,
                                            accuracyPercent = if (newUserRole == "TEACHER") 99 else 80,
                                            xpPoints = if (newUserRole == "TEACHER") 4000 else 1000
                                        )
                                    )
                                    newUserName = ""
                                }
                            )
                        }
                    }
                }

                items(managedUsers, key = { it.docId.ifEmpty { it.id.toString() } }) { u ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(u.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    PillTag(u.role, if (u.role == "TEACHER") CyanGlow else ElectricBlue)
                                }
                                Text("${u.gradeOrDept} • ${u.board} • ${u.accuracyPercent}% accuracy", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteManagedUser(u) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove user", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Create & Launch Test", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text("Build a quick timed assessment directly from the current Question Bank.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Launch Teacher Mock Test",
                            onClick = { onLaunchCustomTest(qSubject) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Schedule Live Class", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = classTitle, onValueChange = { classTitle = it }, label = { Text("Class Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = classTime, onValueChange = { classTime = it }, label = { Text("Schedule Time") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Schedule Class",
                            enabled = classTitle.isNotBlank(),
                            onClick = {
                                onScheduleClass(
                                    LiveClassEntity(
                                        title = classTitle.trim(),
                                        teacherName = profile.name,
                                        subject = qSubject,
                                        chapter = qChapter,
                                        gradeClass = profile.gradeClass,
                                        scheduleTime = classTime.trim(),
                                        status = "UPCOMING",
                                        attendees = 0,
                                        notesSummary = "Teacher-scheduled interactive session with live Q&A."
                                    )
                                )
                                classTitle = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Upload Study Note / Formula Sheet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = noteTitle, onValueChange = { noteTitle = it }, label = { Text("Note Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = noteBody, onValueChange = { noteBody = it }, label = { Text("Key Points / Formulas") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        Spacer(Modifier.height(10.dp))
                        GradientButton(
                            text = "Publish Note to Library",
                            enabled = noteTitle.isNotBlank() && noteBody.isNotBlank(),
                            onClick = {
                                onUploadNote(
                                    StudyNoteEntity(
                                        title = noteTitle.trim(),
                                        subject = qSubject,
                                        chapter = qChapter,
                                        gradeClass = profile.gradeClass,
                                        noteType = NoteCategory.SHORT.name,
                                        summary = "Uploaded by teacher ${profile.name}",
                                        contentBody = noteBody.trim()
                                    )
                                )
                                noteTitle = ""
                                noteBody = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Text("Student Doubt Queue (${pendingDoubts.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                if (pendingDoubts.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("All classroom doubts have been answered!", style = MaterialTheme.typography.bodyMedium, color = edu.success)
                        }
                    }
                } else {
                    items(pendingDoubts, key = { it.docId.ifEmpty { it.id.toString() } }) { doubt ->
                        var localReply by remember(doubt.id) { mutableStateOf("") }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            PillTag("Unanswered Doubt", edu.warning)
                            Spacer(Modifier.height(4.dp))
                            Text("${doubt.senderName}: ${doubt.message}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = localReply,
                                onValueChange = { localReply = it },
                                label = { Text("Write clear explanation") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            GradientButton(
                                text = "Post Answer",
                                enabled = localReply.isNotBlank(),
                                onClick = {
                                    onAnswerDoubt(doubt, localReply)
                                    localReply = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
