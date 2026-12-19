package com.sculptflow.app.platform

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.sculptflow.domain.model.BoyfriendPerk
import java.io.File
import java.io.FileOutputStream

object PerkShareHelper {

    fun sharePerkTicket(context: Context, perk: BoyfriendPerk) {
        val shareIntent = runCatching {
            val file = renderTicketPng(context, perk)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, buildShareMessage(perk))
                putExtra(Intent.EXTRA_SUBJECT, "Boyfriend Perk Pass: ${perk.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrElse {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, buildShareMessage(perk))
                putExtra(Intent.EXTRA_SUBJECT, "Boyfriend Perk Pass: ${perk.title}")
            }
        }

        val chooser = Intent.createChooser(shareIntent, "Share Boyfriend Perk Pass").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildShareMessage(perk: BoyfriendPerk): String =
        "I hit a ${perk.streakTargetDays}-day gym streak on Sculpt & Peach and unlocked: ${perk.title}! Showing my Boyfriend Perk Pass to redeem."

    private fun renderTicketPng(context: Context, perk: BoyfriendPerk): File {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep plum studio backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#110B16"),
                    Color.parseColor("#211229"),
                    Color.parseColor("#130E1A")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Soft warm spotlight glow behind pass
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f,
                height * 0.38f,
                620f,
                Color.parseColor("#4DF59EBB"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width * 0.5f, height * 0.38f, 620f, haloPaint)

        // True scalloped perforated ticket Path
        val left = 84f
        val top = 110f
        val right = width - 84f
        val bottom = height - 110f
        val cardRadius = 56f
        val notchY = height * 0.68f
        val notchRadius = 36f

        val outerRect = RectF(left, top, right, bottom)
        val outerPath = Path().apply {
            addRoundRect(outerRect, cardRadius, cardRadius, Path.Direction.CW)
        }
        val notchPath = Path().apply {
            addCircle(left, notchY, notchRadius, Path.Direction.CW)
            addCircle(right, notchY, notchRadius, Path.Direction.CW)
        }
        val ticketPath = Path().apply {
            op(outerPath, notchPath, Path.Op.DIFFERENCE)
        }

        // Card velvet fill clipped strictly to scalloped ticket path
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, top, right, bottom,
                intArrayOf(
                    Color.parseColor("#2C1C34"),
                    Color.parseColor("#1E1325"),
                    Color.parseColor("#271830")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(ticketPath, cardPaint)

        // Outer rose-gold rim + inner double-hairline ornamental pass border
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                left, top, right, bottom,
                Color.parseColor("#F9A8D4"),
                Color.parseColor("#FDE68A"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(ticketPath, outerBorderPaint)

        val innerMargin = 30f
        val innerRect = RectF(
            left + innerMargin,
            top + innerMargin,
            right - innerMargin,
            bottom - innerMargin
        )
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#55FDE68A")
        }
        canvas.drawRoundRect(innerRect, 36f, 36f, innerBorderPaint)

        // Header Strip ("SCULPT & PEACH // ADMIT ONE" + Serial "NO. XXX")
        val headerLeftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F7B4CB")
            textSize = 26f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("SCULPT & PEACH // ADMIT ONE", left + 64f, top + 92f, headerLeftPaint)

        val headerRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = 26f
            letterSpacing = 0.10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("NO. %03d".format(perk.streakTargetDays), right - 64f, top + 92f, headerRightPaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3DF9A8D4")
            strokeWidth = 2f
        }
        canvas.drawLine(left + 60f, top + 122f, right - 60f, top + 122f, dividerPaint)

        // Streak Badge Pill
        val pillWidth = 510f
        val pillLeft = (width - pillWidth) * 0.5f
        val pillRect = RectF(pillLeft, 290f, pillLeft + pillWidth, 368f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
                Color.parseColor("#F472B6"),
                Color.parseColor("#FBBF24"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(pillRect, 39f, 39f, pillPaint)

        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D0F18")
            textSize = 28f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${perk.streakTargetDays}-DAY CONTINUOUS STREAK",
            width * 0.5f,
            340f,
            pillTextPaint
        )

        // Centered Decorative Star Crest
        val crestCenterY = 445f
        val crestRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#99FDE68A")
        }
        val crestFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2BF472B6")
        }
        canvas.drawCircle(width * 0.5f, crestCenterY, 44f, crestFillPaint)
        canvas.drawCircle(width * 0.5f, crestCenterY, 44f, crestRingPaint)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            style = Paint.Style.FILL
        }
        val starPath = Path().apply {
            moveTo(width * 0.5f, crestCenterY - 20f)
            lineTo(width * 0.5f + 6f, crestCenterY - 6f)
            lineTo(width * 0.5f + 20f, crestCenterY)
            lineTo(width * 0.5f + 6f, crestCenterY + 6f)
            lineTo(width * 0.5f, crestCenterY + 20f)
            lineTo(width * 0.5f - 6f, crestCenterY + 6f)
            lineTo(width * 0.5f - 20f, crestCenterY)
            lineTo(width * 0.5f - 6f, crestCenterY - 6f)
            close()
        }
        canvas.drawPath(starPath, starPaint)

        // Wrapped Title
        val innerTextWidth = (right - left - 136f).toInt()
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 66f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder
            .obtain(perk.title, 0, perk.title.length, titlePaint, innerTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1f)
            .setMaxLines(3)
            .build()

        canvas.save()
        canvas.translate(left + 68f, 535f)
        titleLayout.draw(canvas)
        canvas.restore()

        // Wrapped Subtitle
        val subtitleTop = (535f + titleLayout.height + 34f).coerceAtMost(notchY - 175f)
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3D5E8")
            textSize = 35f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val subtitleLayout = StaticLayout.Builder
            .obtain(perk.subtitle, 0, perk.subtitle.length, subtitlePaint, innerTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1f)
            .setMaxLines(4)
            .build()

        canvas.save()
        canvas.translate(left + 68f, subtitleTop)
        subtitleLayout.draw(canvas)
        canvas.restore()

        // Perforated Tear Line spanning cleanly across side notches
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8CF9A8D4")
            strokeWidth = 3f
            pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
        }
        canvas.drawLine(left + notchRadius + 18f, notchY, right - notchRadius - 18f, notchY, dashPaint)

        // Detachable Stub Content
        val stubLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BFAEC6")
            textSize = 24f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("ISSUED", left + 68f, notchY + 86f, stubLabelPaint)

        val stubDatePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val dateLabel = perk.unlockedDateIso ?: "TODAY"
        canvas.drawText(dateLabel, left + 68f, notchY + 132f, stubDatePaint)

        // Stamp Badge on right of stub
        val stampRect = RectF(right - 390f, notchY + 62f, right - 68f, notchY + 146f)
        val stampFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (perk.isClaimed) Color.parseColor("#2E1E8E5A") else Color.parseColor("#33FBBF24")
        }
        val stampStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = if (perk.isClaimed) Color.parseColor("#886EE7B7") else Color.parseColor("#99FDE68A")
        }
        canvas.drawRoundRect(stampRect, 22f, 22f, stampFillPaint)
        canvas.drawRoundRect(stampRect, 22f, 22f, stampStrokePaint)

        val stampTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (perk.isClaimed) Color.parseColor("#6EE7B7") else Color.parseColor("#FDE68A")
            textSize = 25f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (perk.isClaimed) "CLAIMED" else "VALID • REDEEM",
            stampRect.centerX(),
            stampRect.centerY() + 9f,
            stampTextPaint
        )

        // Minimalist voucher barcode stripes along bottom of stub
        val barTop = notchY + 205f
        val barBottom = barTop + 56f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#66E6D7EA")
        }
        val pattern = intArrayOf(6, 3, 10, 4, 2, 8, 5, 3, 12, 4, 6, 3, 8, 2, 5, 10, 3, 6)
        var bx = left + 76f
        val maxBx = right - 76f
        var idx = 0
        while (bx < maxBx) {
            val w = (pattern[idx % pattern.size] * 4).toFloat()
            val gap = (pattern[(idx + 3) % pattern.size] * 3).toFloat()
            if (bx + w <= maxBx) {
                canvas.drawRect(bx, barTop, bx + w, barBottom, barPaint)
            }
            bx += w + gap
            idx++
        }

        val dir = File(context.cacheDir, "shared_tickets").apply { mkdirs() }
        val file = File(dir, "ticket_${perk.id}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }
}
