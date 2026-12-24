package com.sculptflow.app.designsystem.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sculptflow.app.R
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.BoyfriendPerksCatalog
import com.sculptflow.domain.model.PerkKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * Drawings for the perk scratch card, shared by the card on screen and the picture she sends.
 * The card has its own cute look on purpose and stays light in dark mode (see DESIGN.md).
 */

/** Headings and buttons on the scratch card. SIL OFL, see third_party/mochiy-pop-one. */
val PerkHeadingFont = FontFamily(Font(R.font.mochiy_pop_one, FontWeight.Normal))

/** Handwritten love notes on the scratch card. SIL OFL, see third_party/gaegu. */
val PerkNoteFont = FontFamily(Font(R.font.gaegu_bold, FontWeight.Bold))

enum class PerkLook(
    val gingham: Color,
    val background: Color,
    val deep: Color,
    val ink: Color,
    val foil: Color,
    val foilLight: Color,
    val foilDark: Color,
    val card: Color,
    val soft: Color
) {
    STRAWBERRY(
        gingham = Color(0xFFFFD3E2), background = Color(0xFFFFE6EE), deep = Color(0xFFD0387A),
        ink = Color(0xFF7A1F49), foil = Color(0xFFFF9FC2), foilLight = Color(0xFFFFD0E0),
        foilDark = Color(0xFFF77FAE), card = Color(0xFFFFFAFC), soft = Color(0xFFFFEAF2)
    ),
    LILAC(
        gingham = Color(0xFFDDD0FB), background = Color(0xFFEEE7FF), deep = Color(0xFF8455CF),
        ink = Color(0xFF4B2A86), foil = Color(0xFFC3A6F5), foilLight = Color(0xFFE8DBFF),
        foilDark = Color(0xFFA988EA), card = Color(0xFFFDFBFF), soft = Color(0xFFF3ECFF)
    ),
    CHERRY(
        gingham = Color(0xFFFFC4C9), background = Color(0xFFFFF0EE), deep = Color(0xFFD32F4C),
        ink = Color(0xFF7C1428), foil = Color(0xFFF4657D), foilLight = Color(0xFFFFB3BF),
        foilDark = Color(0xFFDC3F5C), card = Color(0xFFFFFBF8), soft = Color(0xFFFFECEB)
    ),
    PEACH(
        gingham = Color(0xFFFFD2B8), background = Color(0xFFFFEBDD), deep = Color(0xFFBF4B1B),
        ink = Color(0xFF74300F), foil = Color(0xFFFFAE85), foilLight = Color(0xFFFFDCC8),
        foilDark = Color(0xFFF48A58), card = Color(0xFFFFFCFA), soft = Color(0xFFFFF0E6)
    ),
    MINT(
        gingham = Color(0xFFB9EBD6), background = Color(0xFFDFF7EC), deep = Color(0xFF1C7A5E),
        ink = Color(0xFF0F4A39), foil = Color(0xFF86D9B8), foilLight = Color(0xFFCDF3E3),
        foilDark = Color(0xFF55BE97), card = Color(0xFFFAFFFD), soft = Color(0xFFE8FAF2)
    ),
    SKY(
        gingham = Color(0xFFBFDFFB), background = Color(0xFFE1F1FF), deep = Color(0xFF2A6BB0),
        ink = Color(0xFF17406D), foil = Color(0xFF8FC6F5), foilLight = Color(0xFFD0E8FD),
        foilDark = Color(0xFF61A8E6), card = Color(0xFFFAFDFF), soft = Color(0xFFEAF5FF)
    ),
    BUTTER(
        gingham = Color(0xFFFFE59A), background = Color(0xFFFFF5D2), deep = Color(0xFF946000),
        ink = Color(0xFF5C3B00), foil = Color(0xFFFFD257), foilLight = Color(0xFFFFEBA9),
        foilDark = Color(0xFFEBB02B), card = Color(0xFFFFFEF8), soft = Color(0xFFFFF8E0)
    );

    companion object {
        /** A new order every time the app starts; fixed while it runs, so a card keeps its colour. */
        private val shuffled = entries.shuffled()

        fun at(index: Int): PerkLook = shuffled[index.mod(shuffled.size)]

        /** Neighbours on the reward path never share a colour. */
        fun of(perk: BoyfriendPerk): PerkLook {
            val place = BoyfriendPerksCatalog.definitions.indexOfFirst { it.id == perk.definitionId }
            return at(place + (perk.round - 1) * BoyfriendPerksCatalog.of(PerkKind.STREAK).size)
        }
    }
}

private const val HEART =
    "M50 91C20 71 0 53 0 29C0 12 13 2 27 2C38 2 46 8 50 16C54 8 62 2 73 2C87 2 100 12 100 29C100 53 80 71 50 91Z"
const val HEART_HEIGHT_RATIO = 0.94f

private val FaceInk = Color(0xFF5B2338)
private val Pink = Color(0xFFF77FAE)

private val parsedPaths = HashMap<String, Path>()
private fun svg(data: String): Path =
    parsedPaths.getOrPut(data) { PathParser().parsePathString(data).toPath() }

private fun DrawScope.fill(data: String, color: Color, alpha: Float = 1f) =
    drawPath(svg(data), color, alpha)

private fun DrawScope.line(data: String, color: Color, width: Float, alpha: Float = 1f) =
    drawPath(
        svg(data), color, alpha,
        Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

private fun DrawScope.dot(x: Float, y: Float, radius: Float, color: Color) =
    drawCircle(color, radius, Offset(x, y))

private fun DrawScope.oval(x: Float, y: Float, rx: Float, ry: Float, color: Color, alpha: Float = 1f) =
    drawOval(color, Offset(x - rx, y - ry), Size(rx * 2, ry * 2), alpha)

private fun DrawScope.pill(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))

/** Draws [block], written for a [viewWidth]-wide picture, [width] px wide at [topLeft]. */
private inline fun DrawScope.scaled(
    topLeft: Offset,
    width: Float,
    viewWidth: Float,
    crossinline block: DrawScope.() -> Unit
) = withTransform({
    translate(topLeft.x, topLeft.y)
    scale(width / viewWidth, width / viewWidth, Offset.Zero)
}) { block() }

fun heartPath(size: Size, topLeft: Offset = Offset.Zero): Path = Path().apply {
    addPath(svg(HEART))
    transform(Matrix().apply {
        translate(topLeft.x, topLeft.y)
        scale(size.width / 100f, size.height / 94f)
    })
}

object HeartShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(heartPath(size))
}

fun DrawScope.drawHeart(topLeft: Offset, width: Float, color: Color, alpha: Float = 1f) =
    scaled(topLeft, width, 100f) { fill(HEART, color, alpha) }

fun DrawScope.drawGingham(look: PerkLook) {
    drawRect(look.background)
    val stripe = look.gingham.copy(alpha = 0.62f)
    val cell = 22.dp.toPx()
    var x = 0f
    while (x < size.width) {
        drawRect(stripe, Offset(x, 0f), Size(cell, size.height))
        x += cell * 2
    }
    var y = 0f
    while (y < size.height) {
        drawRect(stripe, Offset(0f, y), Size(size.width, cell))
        y += cell * 2
    }
}

/** White card with a scalloped edge (reaching 11dp outside [size]) and a stitched line inside. */
fun DrawScope.drawScallopedCard(look: PerkLook, topLeft: Offset, size: Size) {
    val step = 22.dp.toPx()
    val radius = 11.dp.toPx()
    val columns = (size.width / step).roundToInt().coerceAtLeast(1)
    val rows = (size.height / step).roundToInt().coerceAtLeast(1)
    fun layer(offsetY: Float, color: Color) {
        val o = topLeft + Offset(0f, offsetY)
        drawRect(color, o, size)
        for (i in 0..columns) {
            val x = o.x + size.width * i / columns
            drawCircle(color, radius, Offset(x, o.y))
            drawCircle(color, radius, Offset(x, o.y + size.height))
        }
        for (i in 1 until rows) {
            val y = o.y + size.height * i / rows
            drawCircle(color, radius, Offset(o.x, y))
            drawCircle(color, radius, Offset(o.x + size.width, y))
        }
    }
    layer(8.dp.toPx(), lerp(look.background, look.deep, 0.28f))
    layer(0f, look.card)
    val inset = 5.dp.toPx()
    drawRoundRect(
        color = look.foil,
        topLeft = topLeft + Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(12.dp.toPx()),
        style = Stroke(
            2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
        )
    )
}

/** The heart window with the treat inside, without foil or rim. */
fun DrawScope.drawHeartWindow(look: PerkLook, perkId: String, topLeft: Offset, width: Float) {
    val area = Size(width, width * HEART_HEIGHT_RATIO)
    clipPath(heartPath(area, topLeft)) {
        drawRect(
            Brush.radialGradient(
                0f to Color.White, 0.45f to look.soft, 1f to look.foilLight,
                center = topLeft + Offset(area.width * 0.5f, area.height * 0.4f),
                radius = area.width * 0.75f
            ),
            topLeft, area
        )
    }
    val treat = width * 0.58f
    drawTreat(perkId, topLeft + Offset((width - treat) / 2, (area.height - treat) / 2 - width * 0.03f), treat)
}

fun DrawScope.drawHeartRim(look: PerkLook, topLeft: Offset, width: Float) =
    scaled(topLeft, width, 100f) { line(HEART, look.deep, 2.6f) }

private fun DrawScope.face(x: Float, y: Float, width: Float) = scaled(Offset(x, y), width, 40f) {
    dot(9f, 8f, 3f, FaceInk)
    dot(31f, 8f, 3f, FaceInk)
    dot(10f, 7f, 1f, Color.White)
    dot(32f, 7f, 1f, Color.White)
    line("M16 10q2 4 4 0q2 4 4 0", FaceInk, 1.8f)
    oval(4f, 13f, 3.6f, 2.2f, Color(0xFFFF7FA8), 0.75f)
    oval(36f, 13f, 3.6f, 2.2f, Color(0xFFFF7FA8), 0.75f)
}

/** The drawing for a perk, by its definition id. */
fun DrawScope.drawTreat(perkId: String, topLeft: Offset, width: Float) = scaled(topLeft, width, 120f) {
    when (perkId) {
        "perk_streak_7" -> icedCoffee()
        "perk_streak_15" -> chocolate()
        "perk_streak_30" -> dessert()
        "perk_streak_45" -> burger()
        "perk_streak_60" -> popcorn()
        "perk_total_25" -> snackBag()
        "perk_total_50" -> pancakes()
        "perk_total_100" -> bouquet()
        "perk_total_150" -> necklace()
        "perk_total_200" -> gymOutfit()
        "perk_total_250" -> nailPolish()
        "perk_total_300" -> cosyHouse()
        "perk_total_365" -> dinner()
        "perk_first_goal" -> letter()
        "perk_records_10" -> crown()
        "perk_comeback" -> warmDinner()
        "perk_birthday" -> present()
        "perk_lifted_100000" -> photoFrame()
        else -> wishStar()
    }
}

private fun DrawScope.icedCoffee() {
    line("M72 6l-10 30", Pink, 7f)
    fill("M28 40h64l-8 70q-1 6-7 6H43q-6 0-7-6Z", Color(0xFFC98D62))
    fill("M28 40h64l-3 26q-15 9-29 0t-29 0Z", Color(0xFFFFF0DC))
    fill("M76 40h16l-8 70q-1 6-7 6h-9Z", Color(0xFF7A4326), 0.2f)
    fill("M26 40q2-20 34-20t34 20Z", Color(0xFFFFD0E0))
    pill(21f, 36f, 78f, 9f, 4.5f, Pink)
    face(38f, 72f, 44f)
}

private fun DrawScope.chocolate() {
    fill("M24 14h72v66H24Z", Color(0xFF7A4228))
    pill(29f, 19f, 28f, 22f, 4f, Color(0xFF96573A))
    pill(63f, 19f, 28f, 22f, 4f, Color(0xFF96573A))
    fill("M20 50l10-7 10 7 10-7 10 7 10-7 10 7 10-7 10 7v58q0 6-6 6H26q-6 0-6-6Z", Pink)
    fill("M86 47l4-4 10 7v58q0 6-6 6h-8Z", Color(0xFFC23F77), 0.35f)
    drawHeart(Offset(33f, 58f), 54f, Color.White)
    face(42f, 72f, 36f)
}

private fun DrawScope.dessert() {
    fill("M36 66h48L60 116Z", Color(0xFFE9AD62))
    line("M44 70l26 26M58 68l18 18M76 70L50 96M62 68L44 86", Color(0xFFC98638), 2.5f)
    dot(42f, 52f, 20f, Color(0xFFFFF0C9))
    dot(78f, 52f, 20f, Color(0xFFC9A8F5))
    dot(60f, 36f, 24f, Color(0xFFFF9FC2))
    fill("M28 60q8 14 16 4t16 4 16-4 16-4v8q-32 12-64 0Z", Color.White)
    dot(60f, 10f, 8f, Color(0xFFD9254C))
    line("M61 4q4-6 11-4", Color(0xFF549C65), 3f)
    face(41f, 32f, 38f)
}

private fun DrawScope.burger() {
    val bun = Color(0xFFF0A552)
    fill("M16 54q2-38 44-38t44 38Z", bun)
    oval(42f, 30f, 4f, 2.5f, Color(0xFFFFF3D6))
    oval(60f, 24f, 4f, 2.5f, Color(0xFFFFF3D6))
    oval(78f, 30f, 4f, 2.5f, Color(0xFFFFF3D6))
    fill("M12 56q8 14 16 2t16 2 16-2 16 0 16 0 16-2v10H12Z", Color(0xFF7CC46C))
    fill("M14 66h92l-22 14-14-12-12 0Z", Color(0xFFFFD257))
    pill(14f, 70f, 92f, 14f, 7f, Color(0xFF8A4A30))
    fill("M16 86h88q0 20-18 20H34q-18 0-18-20Z", bun)
    face(38f, 36f, 44f)
}

private fun DrawScope.popcorn() {
    listOf(36f to 38f, 84f to 38f, 50f to 24f, 72f to 24f, 60f to 38f).forEach { (x, y) ->
        dot(x, y, 14.5f, Color(0xFFF2CF7E))
        dot(x, y, 12.5f, Color(0xFFFFF6D8))
    }
    fill("M24 44h72l-9 66q-1 6-7 6H40q-6 0-7-6Z", Color.White)
    val stripe = Color(0xFFF0567F)
    fill("M24 44h13l5 72h-3q-5 0-6-6Z", stripe)
    fill("M50 44h20l-3 72H53Z", stripe)
    fill("M83 44h13l-9 66q-1 6-6 6h-3Z", stripe)
    pill(37f, 64f, 46f, 30f, 15f, Color.White)
    face(41f, 70f, 38f)
}

private fun DrawScope.wishStar() {
    val star = "M60 4l15 25 29 6-20 22 3 29-27-12-27 12 3-29-20-22 29-6Z"
    line("M60 66v50", Color(0xFFC9A8F5), 9f)
    fill(star, Color(0xFFFFD257))
    line(star, Color(0xFFFFD257), 8f)
    fill("M60 4l15 25 29 6-20 22 3 29-27-12Z", Color(0xFFF5B53A), 0.45f)
    fill("M60 88q-22-14-24 2t24 4q22 12 24-4t-24-2", Pink)
    face(39f, 40f, 42f)
}

private fun DrawScope.snackBag() {
    val bag = Color(0xFFFFC94D)
    fill("M26 20h68l-5 14q5 30 0 58l5 14H26l5-14q-5-28 0-58Z", bag)
    fill("M76 20h18l-5 14q5 30 0 58l5 14H76q6-43 0-86Z", Color(0xFFE59A2C), 0.45f)
    line("M30 27h60M30 99h60", Color(0xFFE59A2C), 2.5f)
    drawHeart(Offset(34f, 42f), 52f, Color.White)
    face(43f, 56f, 34f)
    oval(20f, 104f, 13f, 7f, Color(0xFFF2B344))
    oval(101f, 106f, 13f, 7f, Color(0xFFF2B344))
    line("M13 103q7-4 14 0M94 105q7-4 14 0", Color(0xFFFFE3A0), 2.5f)
}

private fun DrawScope.pancakes() {
    oval(60f, 98f, 54f, 10f, Color(0xFFC9A8F5))
    oval(60f, 95f, 54f, 10f, Color(0xFFE8DBFF))
    listOf(76f, 60f, 44f).forEach { y ->
        pill(20f, y + 3f, 80f, 17f, 8.5f, Color(0xFFC98638))
        pill(20f, y, 80f, 16f, 8f, Color(0xFFF2BE73))
    }
    fill("M24 48q0-9 12-9h48q12 0 12 9q0 6-6 6t-6 7q0 6-5 6t-5-7q0-5-8-5H46q-5 0-5 9q0 7-5 7t-5-9q0-8-7-8Z", Color(0xFFA9582A))
    pill(48f, 31f, 24f, 13f, 4f, Color(0xFFFFE28C))
    dot(84f, 34f, 8f, Color(0xFFF0567F))
    line("M84 26q3-5 8-4", Color(0xFF549C65), 3f)
    face(41f, 68f, 38f)
}

private fun DrawScope.flower(x: Float, y: Float, radius: Float, petals: Color) {
    repeat(6) { i ->
        val angle = i * PI.toFloat() / 3
        dot(x + cos(angle) * radius, y + sin(angle) * radius, radius * 0.68f, petals)
    }
    dot(x, y, radius * 0.62f, Color(0xFFFFD257))
}

private fun DrawScope.bouquet() {
    line("M60 70L34 44M60 70V34M60 70L86 44", Color(0xFF549C65), 4f)
    fill("M22 56q12-6 18 8q-14 4-18-8ZM98 56q-12-6-18 8q14 4 18-8Z", Color(0xFF7CC48A))
    flower(34f, 38f, 12f, Color(0xFFFF9FC2))
    flower(86f, 38f, 12f, Color(0xFFC9A8F5))
    flower(60f, 24f, 13f, Color(0xFFF0567F))
    fill("M24 58q36 16 72 0L74 114H46Z", Color(0xFFFFD0E0))
    fill("M96 58L74 114H60L78 63Z", Pink, 0.5f)
    face(42f, 72f, 36f)
    fill("M60 100q-18-11-19 1t19 3q18 9 19-3t-19-1", Color(0xFFD0387A))
}

private fun DrawScope.necklace() {
    line("M20 12Q24 56 60 58Q96 56 100 12", Color(0xFFF5B53A), 4.5f)
    listOf(23f to 28f, 34f to 45f, 86f to 45f, 97f to 28f).forEach { (x, y) -> dot(x, y, 5f, Color(0xFFFFD257)) }
    dot(60f, 58f, 6f, Color(0xFFF5B53A))
    drawHeart(Offset(34f, 62f), 52f, Color(0xFFF0567F))
    fill("M60 73q8-9 18-6q-8 3-10 12Z", Color.White, 0.6f)
    face(43f, 78f, 34f)
    fill("M22 74l3 8 8 3-8 3-3 8-3-8-8-3 8-3ZM98 74l3 8 8 3-8 3-3 8-3-8-8-3 8-3Z", Color(0xFFFFD257))
}

private fun DrawScope.nailPolish() {
    pill(45f, 6f, 30f, 46f, 8f, Color(0xFF5B2338))
    pill(51f, 12f, 5f, 32f, 2.5f, Color(0xFF9A5A74))
    pill(47f, 48f, 26f, 12f, 3f, Color(0xFFFFE28C))
    pill(24f, 56f, 72f, 56f, 18f, Color(0xFFF0567F))
    fill("M80 56q16 2 16 18v20q0 18-18 18h-8q14-20 10-56Z", Color(0xFFC23F77), 0.45f)
    pill(32f, 64f, 7f, 22f, 3.5f, Color(0xFFFFB3CD))
    face(40f, 78f, 40f)
    flower(22f, 34f, 8f, Color(0xFFC9A8F5))
    flower(98f, 34f, 8f, Color(0xFFFF9FC2))
}

private fun DrawScope.cosyHouse() {
    dot(20f, 88f, 15f, Color(0xFF7CC48A))
    dot(101f, 88f, 15f, Color(0xFF7CC48A))
    pill(78f, 16f, 13f, 30f, 3f, Color(0xFFC98638))
    drawHeart(Offset(77f, 0f), 13f, Color(0xFFFF9FC2))
    fill("M26 52h68v50H26Z", Color(0xFFFFF0DC))
    val roof = "M14 56L60 16l46 40Z"
    fill(roof, Color(0xFFF0567F))
    line(roof, Color(0xFFF0567F), 7f)
    drawHeart(Offset(52f, 33f), 16f, Color.White)
    face(40f, 63f, 40f)
    fill("M50 102V92q0-9 10-9t10 9v10Z", Color(0xFF8455CF))
    dot(66f, 94f, 1.8f, Color(0xFFFFD257))
    pill(8f, 100f, 104f, 8f, 4f, Color(0xFF549C65))
}

private fun DrawScope.warmDinner() {
    line("M42 34q-7-8 0-15t0-14M60 34q-7-8 0-15t0-14M78 34q-7-8 0-15t0-14", Color(0xFFFFB3BF), 5f)
    oval(60f, 54f, 44f, 14f, Color(0xFFF2BE73))
    dot(42f, 48f, 9f, Color(0xFF7CC46C))
    dot(60f, 46f, 10f, Color(0xFFFFD257))
    dot(78f, 48f, 9f, Color(0xFFF0567F))
    fill("M10 54h100q0 50-34 52H44Q10 104 10 54Z", Color(0xFF8FC6F5))
    fill("M94 54h16q0 50-34 52h-10q28-16 28-52Z", Color(0xFF61A8E6), 0.6f)
    pill(6f, 50f, 108f, 10f, 5f, Color(0xFFD0E8FD))
    pill(42f, 103f, 36f, 8f, 4f, Color(0xFF61A8E6))
    face(38f, 72f, 44f)
}

private fun DrawScope.present() {
    fill("M60 32Q34 2 26 18t34 14ZM60 32Q86 2 94 18T60 32Z", Color(0xFFF0567F))
    pill(18f, 48f, 84f, 62f, 8f, Color(0xFFC3A6F5))
    pill(53f, 48f, 14f, 62f, 0f, Color(0xFFF0567F))
    pill(11f, 32f, 98f, 20f, 6f, Color(0xFF8455CF))
    pill(53f, 32f, 14f, 20f, 0f, Color(0xFFF0567F))
    dot(60f, 32f, 7f, Color(0xFFD0387A))
    pill(35f, 66f, 50f, 28f, 14f, Color(0xFFFFFAFC))
    face(41f, 71f, 38f)
}

private fun DrawScope.photoFrame() {
    line("M60 4L36 22M60 4L84 22", Color(0xFFC98638), 3.5f)
    dot(60f, 5f, 4.5f, Color(0xFF7A4326))
    pill(12f, 20f, 96f, 88f, 9f, Color(0xFFF5B53A))
    pill(17f, 25f, 86f, 78f, 6f, Color(0xFFFFE28C))
    pill(24f, 32f, 72f, 64f, 3f, Color(0xFFE1F1FF))
    drawHeart(Offset(51f, 36f), 18f, Color(0xFFF0567F))
    dot(43f, 74f, 17f, Color(0xFFFFB38A))
    dot(77f, 74f, 17f, Color(0xFFC3A6F5))
    face(30f, 68f, 26f)
    face(64f, 68f, 26f)
}

private fun DrawScope.gymOutfit() {
    val fabric = Color(0xFFA988EA)
    val trim = Color(0xFF8455CF)
    fill("M36 10h11q2 14 13 14t13-14h11q0 16 8 24v24H28V34q8-8 8-24Z", fabric)
    fill("M28 51h64v8H28Z", trim)
    face(42f, 31f, 36f)
    fill("M30 68h60l8 44H68l-8-24-8 24H22Z", fabric)
    fill("M30 68h60l1.500 8h-63Z", trim)
    drawHeart(Offset(77f, 94f), 11f, Color(0xFFFFD0E0))
}

private fun DrawScope.dinner() {
    drawHeart(Offset(24f, 14f), 14f, Color(0xFFF0567F))
    drawHeart(Offset(80f, 8f), 18f, Color(0xFFFF9FC2))
    dot(60f, 36f, 7f, Color(0xFFF5B53A))
    fill("M16 88q0-46 44-46t44 46Z", Color(0xFFFFD257))
    fill("M78 46q26 10 26 42H84q4-26-6-42Z", Color(0xFFF5B53A), 0.55f)
    line("M30 74q3-14 15-20", Color(0xFFFFF3C4), 5f)
    face(39f, 64f, 42f)
    pill(6f, 88f, 108f, 11f, 5.5f, Color.White)
    pill(6f, 96f, 108f, 5f, 2.5f, Color(0xFFFFB3BF))
}

private fun DrawScope.letter() {
    pill(12f, 26f, 96f, 72f, 9f, Color(0xFFFFD0E0))
    fill("M14 94L52 60h16l38 34q-2 4-7 4H21q-5 0-7-4Z", Color(0xFFFFE4EE))
    fill("M14 30q2-4 7-4h78q5 0 7 4L66 66q-6 5-12 0Z", Color(0xFFFFB9D2))
    line("M15 31L54 66q6 5 12 0L105 31", Pink, 3f)
    drawHeart(Offset(47f, 42f), 26f, Color(0xFFD0387A))
    face(42f, 74f, 36f)
}

private fun DrawScope.crown() {
    val gold = Color(0xFFFFD257)
    val shape = "M20 88L10 38l26 20L60 22l24 36 26-20-10 50Z"
    fill(shape, gold)
    line(shape, gold, 7f)
    fill("M60 22l24 36 26-20-10 50H76q6-34-16-66Z", Color(0xFFF5B53A), 0.45f)
    dot(10f, 36f, 7f, Color(0xFFF0567F))
    dot(60f, 19f, 8f, Color(0xFFF0567F))
    dot(110f, 36f, 7f, Color(0xFFF0567F))
    pill(16f, 86f, 88f, 15f, 7f, Color(0xFFF5B53A))
    listOf(34f, 60f, 86f).forEach { x -> dot(x, 93.5f, 4f, Color.White) }
    face(40f, 60f, 40f)
}

/** Glittery scratch foil over the whole canvas; [scale] shrinks its pattern for small cards. */
fun DrawScope.drawFoil(look: PerkLook, scale: Float = 1f) {
    drawRect(
        Brush.linearGradient(
            0f to look.foil, 0.3f to look.foilLight, 0.5f to look.foil,
            0.75f to look.foilDark, 1f to look.foilLight,
            start = Offset.Zero, end = Offset(size.width, size.height)
        )
    )
    val unit = 1.dp.toPx() * scale
    var row = 0
    var y = 6 * unit
    while (y < size.height) {
        var x = (if (row % 2 == 0) 14 else -6) * unit
        while (x < size.width) {
            drawHeart(Offset(x, y), 15 * unit, Color.White, 0.55f)
            x += 40 * unit
        }
        y += 34 * unit
        row++
    }
    val random = Random(7)
    repeat(260) { i ->
        drawCircle(
            color = if (i % 3 == 0) Color(0xE6FFE28C) else Color(0xCCFFFFFF),
            radius = (0.6f + i % 4 * 0.4f) * unit,
            center = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        )
    }
}

/** The peach mascot, drawn for a 176 x 132 box; its paws rest on the card below. */
fun DrawScope.drawPeach(look: PerkLook, happy: Boolean, topLeft: Offset, width: Float) =
    scaled(topLeft, width, 176f) {
        fill("M88 26C122 10 162 38 158 82C155 116 124 136 88 136C52 136 21 116 18 82C14 38 54 10 88 26Z", Color(0xFFFFB38A))
        fill("M88 26C122 10 162 38 158 82C155 116 124 136 88 136C116 120 120 60 88 26Z", Color(0xFFFF9778))
        line("M36 60C40 44 54 36 66 38", Color(0xFFFFE3CF), 7f)
        fill("M88 27C96 4 122 0 138 8C130 26 108 34 88 27Z", Color(0xFF7CC48A))
        line("M92 25C106 20 120 14 134 9", Color(0xFF549C65), 2.5f)
        fill("M56 26C34 2 14 10 18 28C20 46 40 46 56 32Z", look.deep)
        fill("M60 26C74 -2 98 -2 98 16C98 36 78 42 60 32Z", look.deep)
        dot(58f, 29f, 9f, look.deep)
        line("M26 20q8 6 20 8M90 12q-8 8-22 13", Color.White, 2.5f, 0.6f)
        if (happy) {
            line("M54 79q8-12 16 0M106 79q8-12 16 0", FaceInk, 4f)
            val mouth = "M78 84q10 0 20 0q-1 14-10 14q-9 0-10-14Z"
            fill(mouth, Color(0xFFD9437F))
            line(mouth, FaceInk, 4f)
        } else {
            oval(62f, 76f, 7f, 8.5f, FaceInk)
            oval(114f, 76f, 7f, 8.5f, FaceInk)
            dot(65f, 72f, 3f, Color.White)
            dot(117f, 72f, 3f, Color.White)
            line("M80 86q4 6 8 0q4 6 8 0", FaceInk, 3f)
        }
        oval(46f, 90f, 10f, 6f, Color(0xFFFF6F91), 0.6f)
        oval(130f, 90f, 10f, 6f, Color(0xFFFF6F91), 0.6f)
        listOf(50f, 126f).forEach { x ->
            oval(x, 112f, 14f, 11f, Color(0xFFF08565))
            oval(x, 112f, 12f, 9f, Color(0xFFFFB38A))
        }
    }

/** Which part of the heart is scratched off, counted on points spread across it. */
class ScratchMask(private val points: List<Offset>, private val radius: Float) {
    private val cleared = BooleanArray(points.size)
    private var clearedCount = 0

    val fraction: Float
        get() = if (points.isEmpty()) 0f else clearedCount.toFloat() / points.size

    fun rub(from: Offset, to: Offset) {
        val path = to - from
        val lengthSquared = path.getDistanceSquared()
        points.forEachIndexed { i, point ->
            if (cleared[i]) return@forEachIndexed
            val toPoint = point - from
            val t = if (lengthSquared == 0f) 0f else {
                ((toPoint.x * path.x + toPoint.y * path.y) / lengthSquared).coerceIn(0f, 1f)
            }
            if ((toPoint - path * t).getDistance() < radius) {
                cleared[i] = true
                clearedCount++
            }
        }
    }

    companion object {
        private const val GRID = 22

        fun forHeart(size: Size, radius: Float): ScratchMask {
            val all = List(GRID * GRID) { i ->
                Offset((i % GRID + 0.5f) * size.width / GRID, (i / GRID + 0.5f) * size.height / GRID)
            }
            val heart = heartPath(size)
            val region = android.graphics.Region().apply {
                setPath(
                    heart.asAndroidPath(),
                    android.graphics.Region(0, 0, size.width.toInt(), size.height.toInt())
                )
            }
            val inside = all.filter { region.contains(it.x.toInt(), it.y.toInt()) }
            return ScratchMask(inside.ifEmpty { all }, radius)
        }
    }
}
