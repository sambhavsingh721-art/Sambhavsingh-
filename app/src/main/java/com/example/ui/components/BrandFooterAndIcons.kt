package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.NeonPurple

const val INSTAGRAM_FOUNDER_1_URL = "https://www.instagram.com/thakur_sambhav_singh/"
const val INSTAGRAM_FOUNDER_2_URL = "https://www.instagram.com/thakursuraj_5/"
const val INSTAGRAM_OFFICIAL_URL = "https://www.instagram.com/eduliftofficial/"

fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open link: $url", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun InstagramLogoIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val gradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFFF58529),
                Color(0xFFDD2A7B),
                Color(0xFF8134AF),
                Color(0xFF515BD4)
            ),
            start = Offset(0f, s),
            end = Offset(s, 0f)
        )
        drawRoundRect(
            brush = gradient,
            topLeft = Offset.Zero,
            size = Size(s, s),
            cornerRadius = CornerRadius(s * 0.28f, s * 0.28f)
        )
        val strokeW = s * 0.085f
        val pad = s * 0.18f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(pad, pad),
            size = Size(s - pad * 2, s - pad * 2),
            cornerRadius = CornerRadius(s * 0.2f, s * 0.2f),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = Color.White,
            radius = s * 0.165f,
            center = Offset(s / 2f, s / 2f),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = Color.White,
            radius = s * 0.048f,
            center = Offset(s * 0.69f, s * 0.31f)
        )
    }
}

enum class FooterInfoTopic(val title: String) {
    CONTACT("Contact Us"),
    PRIVACY("Privacy Policy"),
    TERMS("Terms and Conditions"),
    HELP("Help and Support")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EduLiftFooter(
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val edu = LocalEduColors.current
    var activeTopic by remember { mutableStateOf<FooterInfoTopic?>(null) }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shapeRadius = 22.dp,
        borderColor = edu.accentCyan.copy(alpha = 0.28f)
    ) {
        Text(
            text = "EDULIFT VERSE",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Learn Today. Lead Tomorrow.",
            style = MaterialTheme.typography.bodySmall,
            color = edu.accentCyan
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = edu.glassBorder)
        Spacer(Modifier.height(12.dp))

        FooterHandleRow(
            label = "Co-Founder:",
            handle = "@thakur_sambhav_singh",
            onClick = { openExternalUrl(context, INSTAGRAM_FOUNDER_1_URL) },
            testTag = "footer_founder_1"
        )
        FooterHandleRow(
            label = "Co-Founder:",
            handle = "@thakursuraj_5",
            onClick = { openExternalUrl(context, INSTAGRAM_FOUNDER_2_URL) },
            testTag = "footer_founder_2"
        )
        FooterHandleRow(
            label = "Official Instagram:",
            handle = "@eduliftofficial",
            onClick = { openExternalUrl(context, INSTAGRAM_OFFICIAL_URL) },
            testTag = "footer_official_ig"
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = edu.glassBorder)
        Spacer(Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FooterLinkChip("About Us", onClick = onOpenAbout, testTag = "footer_about_us")
            FooterLinkChip("Contact Us", onClick = { activeTopic = FooterInfoTopic.CONTACT }, testTag = "footer_contact_us")
            FooterLinkChip("Privacy Policy", onClick = { activeTopic = FooterInfoTopic.PRIVACY }, testTag = "footer_privacy")
            FooterLinkChip("Terms and Conditions", onClick = { activeTopic = FooterInfoTopic.TERMS }, testTag = "footer_terms")
            FooterLinkChip("Help and Support", onClick = { activeTopic = FooterInfoTopic.HELP }, testTag = "footer_help")
        }
    }

    activeTopic?.let { topic ->
        AlertDialog(
            onDismissRequest = { activeTopic = null },
            title = { Text(topic.title) },
            text = {
                Text(
                    text = when (topic) {
                        FooterInfoTopic.CONTACT ->
                            "Connect with EduLift Verse officially on Instagram:\n@eduliftofficial\n\nCo-Founders:\n• @thakur_sambhav_singh\n• @thakursuraj_5"
                        FooterInfoTopic.PRIVACY ->
                            "EduLift Verse uses Google Sign-In and Cloud Firestore to store your profile, study progress, bookmarks, and exam results securely. Students can access only their own private records, and photos attached to AI doubts are processed only for generating solutions."
                        FooterInfoTopic.TERMS ->
                            "Official questions, study materials, and examination scores are protected by role-based Firestore security rules. Community discussions must remain respectful and educational; posts violating guidelines may be reported and removed by moderators."
                        FooterInfoTopic.HELP ->
                            "• Questions not appearing? An admin can seed the starter curriculum inside More → Admin & Teacher Panel.\n• Need concept help? Use the AI Tutor tab (English & Hindi).\n• For account or content support, reach out via @eduliftofficial on Instagram."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                if (topic == FooterInfoTopic.CONTACT || topic == FooterInfoTopic.HELP) {
                    TextButton(
                        onClick = {
                            openExternalUrl(context, INSTAGRAM_OFFICIAL_URL)
                            activeTopic = null
                        }
                    ) { Text("Open @eduliftofficial") }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTopic = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FooterHandleRow(
    label: String,
    handle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InstagramLogoIcon(size = 20.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = handle,
            style = MaterialTheme.typography.labelLarge,
            color = CyanGlow
        )
    }
}

@Composable
private fun FooterLinkChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val edu = LocalEduColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElectricBlue.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.25f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
