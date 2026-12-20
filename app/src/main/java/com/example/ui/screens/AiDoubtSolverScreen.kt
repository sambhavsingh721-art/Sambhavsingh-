package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiMessage
import com.example.ui.components.GlassCard
import com.example.ui.components.PillTag
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.VibrantViolet

@Composable
fun AiDoubtSolverScreen(
    messages: List<AiMessage>,
    isThinking: Boolean,
    selectedLanguage: String,
    onLanguageChange: (String) -> Unit,
    onAskTutor: (String, String?) -> Unit,
    onAskTutorWithContext: ((prompt: String, imageUri: String?, subject: String, chapter: String, mode: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val edu = LocalEduColors.current
    var promptText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedSubject by remember { mutableStateOf("All") }
    var chapterText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("STEP_BY_STEP") }

    // Zero-permission Android Photo Picker (Play policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachedImageUri = uri
    }

    val sendPrompt: (String, String?) -> Unit = { p, img ->
        if (onAskTutorWithContext != null) {
            onAskTutorWithContext(p, img, selectedSubject, chapterText.trim(), selectedMode)
        } else {
            onAskTutor(p, img)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("ai_doubt_chat_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_tutor_1797622299262),
                        contentDescription = "AI Doubt Solver orb",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(Color(0xDD0A102A), Color(0x661E1B4B))))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillTag("24/7 AI Tutor", CyanGlow)
                            PillTag("Gemini AI", edu.success)
                        }
                        Column {
                            Text("Personal Study Tutor", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text("Step-by-step • Photo Solve • Practice Qs • EN / HI", style = MaterialTheme.typography.bodySmall, color = Color(0xFFDCE7FF))
                        }
                    }
                }
            }

            // Live Gemini AI status banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = edu.accentCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, edu.accentCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = edu.accentCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.ai_firebase_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Language + Mode + Chapter-wise Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Language:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                        listOf("English", "Hindi").forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val modes = listOf(
                            "STEP_BY_STEP" to "Step-by-Step",
                            "SIMPLE_EXAMPLE" to "Simple Examples",
                            "PRACTICE_QS" to "Generate Practice Qs",
                            "CONCEPT_DEEP" to "Chapter Notes"
                        )
                        items(modes) { (key, label) ->
                            FilterChip(
                                selected = selectedMode == key,
                                onClick = { selectedMode = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("All", "Mathematics", "Physics", "Chemistry", "Biology", "English", "Social Science")) { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(subj) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = chapterText,
                        onValueChange = { chapterText = it },
                        placeholder = { Text("Optional chapter focus (e.g., Electricity, Trigonometry)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Messages thread
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    if (msg.isUser) {
                        Surface(
                            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                                .background(Brush.horizontalGradient(listOf(ElectricBlue, VibrantViolet)))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (msg.imageUri != null) {
                                    AsyncImage(
                                        model = msg.imageUri,
                                        contentDescription = "Attached question photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(msg.text, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    } else if (msg.text.isNotEmpty() || msg.isError) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(0.95f),
                            shapeRadius = 18.dp
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(msg.language, CyanGlow)
                                if (msg.isError) {
                                    PillTag("Error", MaterialTheme.colorScheme.error)
                                } else {
                                    PillTag("Live AI", edu.success)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            if (msg.followUpPrompts.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(msg.followUpPrompts) { prompt ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { sendPrompt(prompt, null) },
                                            label = { Text(prompt) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isThinking) {
                item {
                    GlassCard(shapeRadius = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = edu.accentCyan)
                            Spacer(Modifier.width(10.dp))
                            Text("Thinking with Gemini AI…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Composer Bar
        Surface(color = edu.glassFill, border = BorderStroke(1.dp, edu.glassBorder)) {
            Column(modifier = Modifier.padding(12.dp)) {
                attachedImageUri?.let { uri ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Selected question image preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Question image attached", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { attachedImageUri = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove attached image")
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("attach_image_button")
                    ) {
                        Icon(
                            Icons.Default.AddPhotoAlternate,
                            contentDescription = stringResource(id = R.string.attach_image),
                            tint = edu.accentCyan
                        )
                    }
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = { Text(stringResource(id = R.string.ask_ai_placeholder)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )
                    IconButton(
                        onClick = {
                            sendPrompt(promptText, attachedImageUri?.toString())
                            promptText = ""
                            attachedImageUri = null
                        },
                        enabled = !isThinking && (promptText.isNotBlank() || attachedImageUri != null),
                        modifier = Modifier.testTag("send_ai_prompt_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask AI Tutor", tint = edu.accentCyan)
                    }
                }
            }
        }
    }
}
