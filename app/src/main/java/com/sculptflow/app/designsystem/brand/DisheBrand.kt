package com.sculptflow.app.designsystem.brand

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.sculptflow.app.R

/**
 * The dishé brand: colours, type and the "growing plates" mark.
 *
 * The mark is three plates that grow along a dotted path, start ring → sand plate → coral
 * goal plate (progressive overload, and a direction). The same mark is the launcher icon
 * (res/drawable/ic_launcher_foreground.xml) and the logo, so keep the two in step.
 */
object DisheBrand {
    val Carbon = Color(0xFF15171B)
    val Coral = Color(0xFFFF6B57)
    val Sand = Color(0xFFF2E6D8)
    val Ember = Color(0xFFD2412E)
    val Stone = Color(0xFFB9B3AB)

    /** Sora: "dishé" is always Sora 800; buttons use 700 and the tagline 600. */
    val Sora = FontFamily(
        Font(R.font.sora_semibold, FontWeight.SemiBold),
        Font(R.font.sora_bold, FontWeight.Bold),
        Font(R.font.sora_extrabold, FontWeight.ExtraBold)
    )

    /** Baloo Tamma 2 for ದಿಶೆ. Bundled so Kannada renders the same offline on every phone. */
    val BalooTamma2 = FontFamily(
        Font(R.font.baloo_tamma_2_bold, FontWeight.Bold)
    )

    const val NAME = "dishé"
    const val NAME_KANNADA = "ದಿಶೆ"
    const val TAGLINE_FIRST = "Your direction."
    const val TAGLINE_SECOND = "Your journey."

    /**
     * The wordmark as drawn: "dish" in [base] and the é in coral. Use it wherever the app shows
     * the name large (welcome page, About). Small system text (notifications, widgets) stays plain.
     */
    fun wordmark(base: Color = Sand, accent: Color = Coral): AnnotatedString = buildAnnotatedString {
        withStyle(SpanStyle(color = base)) { append("dish") }
        withStyle(SpanStyle(color = accent)) { append("é") }
    }
}

private data class Plate(val cx: Float, val cy: Float, val outer: Float, val hole: Float, val goal: Boolean)

// Geometry from the final brand files, in a 100 × 100 box.
private val Plates = listOf(
    Plate(22f, 80f, 6.25f, 3.75f, goal = false),
    Plate(46f, 56f, 8.5f, 2.8f, goal = false),
    Plate(74f, 28f, 14f, 4f, goal = true)
)
private val PathDots = listOf(Offset(30f, 72f), Offset(36f, 66f), Offset(56f, 46f), Offset(61.5f, 40.5f))
private const val DOT_RADIUS = 1.35f

/**
 * The growing plates mark. [plateColor] and [goalColor] default to the dark-background look
 * (sand plates, coral goal); pass Carbon/Coral for light backgrounds, or one colour for mono.
 */
@Composable
fun DisheMark(
    modifier: Modifier = Modifier,
    plateColor: Color = DisheBrand.Sand,
    goalColor: Color = DisheBrand.Coral,
    contentDescription: String? = DisheBrand.NAME
) {
    val label = contentDescription
    val semantics = if (label != null) {
        Modifier.semantics { this.contentDescription = label }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.then(semantics)) {
        drawDisheMark(plateColor, goalColor)
    }
}

fun DrawScope.drawDisheMark(plateColor: Color, goalColor: Color) {
    val unit = size.minDimension / 100f
    val left = (size.width - 100f * unit) / 2f
    val top = (size.height - 100f * unit) / 2f
    fun at(x: Float, y: Float) = Offset(left + x * unit, top + y * unit)

    Plates.forEach { plate ->
        val center = at(plate.cx, plate.cy)
        val ring = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(Rect(center, plate.outer * unit))
            addOval(Rect(center, plate.hole * unit))
        }
        drawPath(ring, color = if (plate.goal) goalColor else plateColor)
    }
    PathDots.forEach { dot ->
        drawCircle(color = plateColor.copy(alpha = plateColor.alpha * 0.6f), radius = DOT_RADIUS * unit, center = at(dot.x, dot.y))
    }
}
