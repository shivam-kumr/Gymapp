package com.sculptflow.app.platform

import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.app.presentation.components.prettyDateLabel
import com.sculptflow.app.presentation.components.formatVolume
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.sculptflow.domain.model.WorkoutCompletionRecap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object WorkoutShareHelper {

    fun shareWorkoutRecap(context: Context, recap: WorkoutCompletionRecap, weightUnit: WeightUnit) {
        val shareIntent = runCatching {
            val file = renderRecapPng(context, recap, weightUnit)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, buildRecapMessage(recap))
                putExtra(Intent.EXTRA_SUBJECT, "Sculpt & Peach Workout Complete: ${recap.dayType.label}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrElse {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, buildRecapMessage(recap))
            }
        }

        val chooser = Intent.createChooser(shareIntent, "Share Workout Summary").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildRecapMessage(recap: WorkoutCompletionRecap): String = buildString {
        append("Completed ${recap.dayType.label} on Sculpt & Peach!")
        append(" • ${recap.completedCount} exercises")
        if (recap.totalVolumeKg > 0.0) {
            append(" • ${recap.totalVolumeKg.roundToInt()} kg volume")
        }
        if (recap.currentStreakDays > 0) {
            append(" • ${recap.currentStreakDays}-day streak!")
        }
    }

    private fun renderRecapPng(context: Context, recap: WorkoutCompletionRecap, weightUnit: WeightUnit): File {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#131113"),
                    Color.parseColor("#1D1924"),
                    Color.parseColor("#122624")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cardRect = RectF(72f, 110f, width - 72f, height - 110f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF201C22")
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#FF39C6B2")
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF39C6B2")
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("SCULPT & PEACH • SESSION COMPLETE", 132f, 210f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(recap.dayType.label, 132f, 308f, titlePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB8AFB3")
            textSize = 34f
        }
        canvas.drawText("${prettyDateLabel(recap.dateIso)}  •  ${recap.currentStreakDays}-Day Streak", 132f, 368f, datePaint)

        // Stat blocks
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF39C6B2")
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB8AFB3")
            textSize = 30f
        }
        canvas.drawText("${recap.completedCount}", 132f, 520f, statValuePaint)
        canvas.drawText("EXERCISES", 132f, 562f, statLabelPaint)

        val volStr = formatVolume(recap.totalVolumeKg, weightUnit)
        canvas.drawText(volStr, 540f, 520f, statValuePaint)
        canvas.drawText("VOLUME MOVED", 540f, 562f, statLabelPaint)

        if (recap.newPrNames.isNotEmpty()) {
            val prPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFFFBE6B")
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                "NEW PERSONAL BEST: ${recap.newPrNames.first()}",
                132f,
                700f,
                prPaint
            )
        }

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF7F3F0")
            textSize = 38f
        }
        val quoteLayout = StaticLayout.Builder
            .obtain(recap.encouragementNote, 0, recap.encouragementNote.length, quotePaint, width - 264)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.0f)
            .build()
        canvas.save()
        canvas.translate(132f, 820f)
        quoteLayout.draw(canvas)
        canvas.restore()

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF8E8589")
            textSize = 28f
        }
        val footerText = recap.nextPerkDaysRemaining?.let { left ->
            recap.nextPerkTitle?.let { "${PerkText.gymDays(left)} until my next treat" }
        } ?: "Consistency pays off quietly every week."
        canvas.drawText(footerText, 132f, height - 180f, footerPaint)

        val dir = File(context.cacheDir, "shared_passes").apply { mkdirs() }
        val file = File(dir, "workout_recap_${recap.dateIso}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        return file
    }
}
