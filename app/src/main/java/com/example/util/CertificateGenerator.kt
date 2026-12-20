package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CertificateGenerator {

    fun generateAndShareCertificate(
        context: Context,
        studentName: String,
        achievementTitle: String,
        achievementSubtitle: String,
        boardLabel: String
    ): Result<String> {
        val pdf = PdfDocument()
        return try {
            val width = 842
            val height = 595
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Deep navy background
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.parseColor("#0A102A"), Color.parseColor("#181642"), Color.parseColor("#0F172A")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Outer blue-purple gradient border
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 8f
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.parseColor("#22D3EE"), Color.parseColor("#3B82F6"), Color.parseColor("#A855F7")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 22f, 22f, borderPaint)

            // Subtle inner hairline border
            val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                color = Color.parseColor("#55FFFFFF")
            }
            canvas.drawRoundRect(RectF(42f, 42f, width - 42f, height - 42f), 16f, 16f, innerBorder)

            // Brand header
            val centerX = width / 2f
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22D3EE")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.16f
            }
            canvas.drawText("EDULIFT VERSE", centerX, 96f, brandPaint)

            val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B8C7F0")
                textSize = 13f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Learn Today. Lead Tomorrow.", centerX, 118f, taglinePaint)

            // Title
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 40f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Certificate of Achievement", centerX, 182f, titlePaint)

            // Divider
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    centerX - 180f, 0f, centerX + 180f, 0f,
                    intArrayOf(Color.TRANSPARENT, Color.parseColor("#38BDF8"), Color.parseColor("#A855F7"), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
                strokeWidth = 2.5f
            }
            canvas.drawLine(centerX - 180f, 204f, centerX + 180f, 204f, linePaint)

            // Presented to
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 15f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("This is proudly presented to", centerX, 244f, labelPaint)

            // Recipient name
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(studentName.ifBlank { "Student" }, centerX, 296f, namePaint)

            // Achievement description
            canvas.drawText("for earning the achievement", centerX, 336f, labelPaint)

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FBBF24")
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(achievementTitle, centerX, 382f, badgePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                textSize = 15f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("$achievementSubtitle • $boardLabel", centerX, 412f, subPaint)

            // Footer metadata
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            val footLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 13f
                textAlign = Paint.Align.LEFT
            }
            val footRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 13f
                textAlign = Paint.Align.RIGHT
            }
            val boldSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            canvas.drawText("Issued on: $dateStr", 78f, 512f, footLeft)
            canvas.drawText("Official: @eduliftofficial", 78f, 532f, footLeft)

            canvas.drawText("EduLift Verse Leadership", width - 78f, 512f, boldSmall)
            canvas.drawText("Co-Founders: @thakur_sambhav_singh • @thakursuraj_5", width - 78f, 532f, footRight)

            pdf.finishPage(page)

            val safeName = achievementTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            val fileName = "edulift_certificate_${safeName}.pdf"

            // Save to cache for FileProvider sharing
            val cacheDir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val cacheFile = File(cacheDir, fileName)
            FileOutputStream(cacheFile).use { out ->
                pdf.writeTo(out)
            }

            // Also save directly to Downloads on Android 10+ (zero permissions required)
            var savedLabel = "Ready to share"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/EduLiftVerse")
                }
                val downloadUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (downloadUri != null) {
                    context.contentResolver.openOutputStream(downloadUri)?.use { out ->
                        cacheFile.inputStream().use { it.copyTo(out) }
                    }
                    savedLabel = "Saved to Downloads/EduLiftVerse/$fileName"
                }
            }

            val shareUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, "EduLift Verse Certificate — $achievementTitle")
                putExtra(Intent.EXTRA_TEXT, "Earned '$achievementTitle' on EduLift Verse! Learn Today. Lead Tomorrow.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share or Save Certificate").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)

            Result.success(savedLabel)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdf.close()
        }
    }
}
