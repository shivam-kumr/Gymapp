package com.sculptflow.app.platform

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.FontRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.sculptflow.app.R
import com.sculptflow.app.designsystem.components.HEART_HEIGHT_RATIO
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.drawGingham
import com.sculptflow.app.designsystem.components.drawHeart
import com.sculptflow.app.designsystem.components.drawHeartRim
import com.sculptflow.app.designsystem.components.drawHeartWindow
import com.sculptflow.app.designsystem.components.drawPeach
import com.sculptflow.app.designsystem.components.drawScallopedCard
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk
import java.io.File
import java.io.FileOutputStream

object PerkShareHelper {

    fun sharePerkTicket(context: Context, perk: BoyfriendPerk) {
        val message = PerkText.shareMessage(perk)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_SUBJECT, "My gym reward: ${perk.title}")
        }
        // If the picture can't be made, the message is still sent on its own.
        runCatching {
            val file = renderCardPng(context, perk)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.onSuccess { uri ->
            shareIntent.type = "image/png"
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri)
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Show him").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** The opened scratch card as a picture, using the same drawings as the screen. */
    internal fun renderCardPng(context: Context, perk: BoyfriendPerk): File {
        val look = PerkLook.of(perk)
        val unit = 2.7f // px per dp: a 400dp wide card becomes 1080px
        val width = 400 * unit

        fun text(content: String, @FontRes font: Int, size: Float, color: Color, outline: Boolean = false) =
            StaticLayout.Builder.obtain(
                content, 0, content.length,
                TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = ResourcesCompat.getFont(context, font)
                    textSize = size * unit
                    this.color = color.toArgb()
                    if (outline) {
                        style = Paint.Style.STROKE
                        strokeWidth = 6 * unit
                        strokeJoin = Paint.Join.ROUND
                    }
                },
                (300 * unit).toInt()
            ).setAlignment(Layout.Alignment.ALIGN_CENTER).build()

        val heading = PerkText.heading(perk)
        val headingBack = text(heading, R.font.mochiy_pop_one, 28f, Color.White, outline = true)
        val headingFront = text(heading, R.font.mochiy_pop_one, 28f, look.deep)
        val title = text(perk.title, R.font.mochiy_pop_one, 21f, look.deep)
        val note = text(perk.subtitle, R.font.gaegu_bold, 21f, look.ink)
        val brand = text("Sculpt & Peach", R.font.mochiy_pop_one, 14f, look.ink)

        val headingTop = 24 * unit
        val peachTop = headingTop + headingFront.height + 12 * unit
        val cardTop = peachTop + 98 * unit
        val heartTop = cardTop + 30 * unit
        val heartWidth = 270 * unit
        val titleTop = heartTop + heartWidth * HEART_HEIGHT_RATIO + 10 * unit
        val noteTop = titleTop + title.height + 6 * unit
        val cardBottom = noteTop + note.height + 24 * unit
        val brandTop = cardBottom + 32 * unit
        val height = brandTop + brand.height + 20 * unit

        val bitmap = Bitmap.createBitmap(width.toInt(), height.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap.asImageBitmap())
        fun draw(layout: StaticLayout, top: Float) = with(canvas.nativeCanvas) {
            save()
            translate((width - layout.width) / 2, top)
            layout.draw(this)
            restore()
        }
        CanvasDrawScope().draw(Density(unit), LayoutDirection.Ltr, canvas, Size(width, height)) {
            drawGingham(look)
            draw(headingBack, headingTop)
            draw(headingFront, headingTop)
            drawScallopedCard(look, Offset(24 * unit, cardTop), Size(352 * unit, cardBottom - cardTop))
            val heart = Offset((width - heartWidth) / 2, heartTop)
            drawHeartWindow(look, perk.definitionId, heart, heartWidth)
            drawHeartRim(look, heart, heartWidth)
            drawPeach(look, happy = true, topLeft = Offset(112 * unit, peachTop), width = 176 * unit)
            draw(title, titleTop)
            draw(note, noteTop)
            draw(brand, brandTop)
            if (perk.isClaimed) {
                val claimed = text("Claimed", R.font.mochiy_pop_one, 14f, Color.White)
                val stamp = Offset(286 * unit, cardTop + 18 * unit)
                with(canvas.nativeCanvas) {
                    save()
                    rotate(14f, stamp.x + 48 * unit, stamp.y + 45 * unit)
                }
                drawHeart(stamp, 96 * unit, Color.White)
                drawHeart(stamp + Offset(4.8f * unit, 4.3f * unit), 86.4f * unit, look.deep)
                with(canvas.nativeCanvas) {
                    translate(stamp.x + 48 * unit - claimed.width / 2, stamp.y + 40 * unit - claimed.height / 2)
                    claimed.draw(this)
                    restore()
                }
            }
        }

        val dir = File(context.cacheDir, "shared_tickets").apply { mkdirs() }
        val file = File(dir, "ticket_${perk.definitionId}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }
}
