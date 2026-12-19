package com.sculptflow.app.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.domain.model.MuscleGroup

/**
 * One muscle of the map. [points] are the LEFT half of the body in a 200 x 440 view box
 * (x, y pairs); the right half is mirrored at runtime.
 */
class AnatomyRegion(
    val id: String,
    val group: MuscleGroup,
    val label: String,
    val points: FloatArray
)

/**
 * Hand-drawn, stylised front/back anatomy for Sculpt & Peach (original artwork made for this
 * app, no third-party assets). Proportions follow a female athletic figure; muscles are
 * separate shapes so each can be shaded and tapped on its own.
 */
object AnatomyArt {
    const val VIEW_W = 200f
    const val VIEW_H = 432f

    val SilhouetteLeft = floatArrayOf(100f, 46f, 92f, 47f, 90f, 58f, 80f, 65f, 64f, 71f, 54f, 77f, 48f, 88f, 46f, 102f, 45f, 122f, 43f, 144f, 40f, 166f, 37f, 190f, 35f, 206f, 32f, 216f, 34f, 228f, 40f, 231f, 44f, 222f, 44f, 206f, 47f, 188f, 51f, 168f, 55f, 148f, 58f, 128f, 60f, 118f, 62f, 134f, 68f, 158f, 68f, 176f, 63f, 196f, 58f, 214f, 57f, 240f, 59f, 270f, 62f, 296f, 61f, 312f, 60f, 334f, 63f, 362f, 68f, 392f, 69f, 404f, 63f, 414f, 65f, 422f, 84f, 422f, 86f, 410f, 86f, 396f, 88f, 366f, 90f, 334f, 90f, 312f, 92f, 296f, 94f, 268f, 96f, 246f, 100f, 238f)

    val FrontRegions = listOf(
        AnatomyRegion("delt_f", MuscleGroup.SHOULDERS, "Front delts", floatArrayOf(62f, 76f, 72f, 73f, 77f, 82f, 72f, 96f, 62f, 108f, 52f, 113f, 48f, 100f, 51f, 86f)),
        AnatomyRegion("pec", MuscleGroup.CHEST, "Chest", floatArrayOf(77f, 81f, 98f, 83f, 98f, 111f, 92f, 119f, 80f, 121f, 70f, 116f, 66f, 104f, 70f, 90f)),
        AnatomyRegion("bicep", MuscleGroup.BICEPS, "Biceps", floatArrayOf(53f, 116f, 60f, 112f, 62f, 124f, 60f, 140f, 55f, 150f, 49f, 150f, 47f, 134f)),
        AnatomyRegion("forearm_f", MuscleGroup.FOREARMS, "Forearms", floatArrayOf(44f, 155f, 52f, 152f, 55f, 160f, 51f, 178f, 45f, 200f, 40f, 199f, 39f, 180f, 41f, 164f)),
        AnatomyRegion("oblique", MuscleGroup.ABS_CORE, "Obliques", floatArrayOf(68f, 124f, 82f, 127f, 84f, 148f, 84f, 176f, 80f, 194f, 71f, 190f, 69f, 172f, 67f, 148f)),
        AnatomyRegion("abs1", MuscleGroup.ABS_CORE, "Abs", floatArrayOf(87f, 124f, 98f, 124f, 98f, 143f, 87f, 142f)),
        AnatomyRegion("abs2", MuscleGroup.ABS_CORE, "Abs", floatArrayOf(87f, 146f, 98f, 146f, 98f, 166f, 87f, 165f)),
        AnatomyRegion("abs3", MuscleGroup.ABS_CORE, "Abs", floatArrayOf(87f, 169f, 98f, 169f, 98f, 206f, 93f, 206f, 88f, 196f)),
        AnatomyRegion("quad_out", MuscleGroup.QUADS, "Outer quads", floatArrayOf(61f, 216f, 72f, 214f, 75f, 236f, 75f, 268f, 73f, 292f, 66f, 298f, 60f, 276f, 58f, 244f)),
        AnatomyRegion("quad_mid", MuscleGroup.QUADS, "Quads", floatArrayOf(76f, 212f, 88f, 218f, 90f, 240f, 86f, 268f, 80f, 290f, 77f, 268f, 77f, 236f)),
        AnatomyRegion("quad_in", MuscleGroup.QUADS, "Inner quads", floatArrayOf(88f, 258f, 94f, 254f, 95f, 276f, 90f, 298f, 83f, 300f, 81f, 292f, 86f, 276f)),
        AnatomyRegion("adductor", MuscleGroup.GLUTES, "Inner thighs", floatArrayOf(90f, 234f, 97f, 238f, 95f, 256f, 91f, 260f)),
        AnatomyRegion("calf_f", MuscleGroup.CALVES, "Calves", floatArrayOf(63f, 316f, 73f, 312f, 78f, 330f, 77f, 356f, 71f, 388f, 66f, 374f, 62f, 346f))
    )
    val BackRegions = listOf(
        AnatomyRegion("trap_b", MuscleGroup.BACK, "Traps & upper back", floatArrayOf(100f, 50f, 92f, 58f, 80f, 66f, 68f, 74f, 78f, 84f, 88f, 98f, 96f, 118f, 100f, 132f)),
        AnatomyRegion("delt_b", MuscleGroup.SHOULDERS, "Rear delts", floatArrayOf(60f, 76f, 70f, 74f, 75f, 83f, 70f, 98f, 58f, 110f, 50f, 108f, 48f, 96f, 52f, 84f)),
        AnatomyRegion("tricep", MuscleGroup.TRICEPS, "Triceps", floatArrayOf(50f, 112f, 60f, 108f, 62f, 126f, 60f, 146f, 54f, 152f, 48f, 148f, 46f, 128f)),
        AnatomyRegion("forearm_b", MuscleGroup.FOREARMS, "Forearms", floatArrayOf(44f, 155f, 52f, 152f, 55f, 160f, 51f, 178f, 45f, 200f, 40f, 199f, 39f, 180f, 41f, 164f)),
        AnatomyRegion("lat", MuscleGroup.BACK, "Lats", floatArrayOf(70f, 88f, 80f, 92f, 90f, 118f, 93f, 144f, 88f, 164f, 78f, 174f, 68f, 166f, 64f, 140f, 64f, 108f)),
        AnatomyRegion("lowback", MuscleGroup.BACK, "Lower back", floatArrayOf(92f, 134f, 98f, 140f, 98f, 200f, 90f, 198f, 86f, 178f, 89f, 154f)),
        AnatomyRegion("glute", MuscleGroup.GLUTES, "Glutes", floatArrayOf(64f, 201f, 80f, 199f, 98f, 206f, 98f, 236f, 90f, 246f, 76f, 248f, 64f, 238f, 60f, 220f)),
        AnatomyRegion("ham_out", MuscleGroup.HAMSTRINGS, "Hamstrings", floatArrayOf(60f, 252f, 74f, 252f, 78f, 280f, 74f, 300f, 66f, 298f, 61f, 276f)),
        AnatomyRegion("ham_in", MuscleGroup.HAMSTRINGS, "Hamstrings", floatArrayOf(79f, 252f, 92f, 254f, 92f, 280f, 86f, 300f, 79f, 296f, 81f, 276f)),
        AnatomyRegion("calf_lat", MuscleGroup.CALVES, "Calves", floatArrayOf(62f, 314f, 74f, 310f, 76f, 334f, 72f, 356f, 66f, 358f, 61f, 336f)),
        AnatomyRegion("calf_med", MuscleGroup.CALVES, "Calves", floatArrayOf(77f, 310f, 88f, 314f, 88f, 340f, 80f, 364f, 74f, 356f, 78f, 334f))
    )

    /** Muscle groups the map can show, in head-to-toe order (for legends and lists). */
    val MappedGroups: List<MuscleGroup> = listOf(
        MuscleGroup.SHOULDERS, MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.BICEPS,
        MuscleGroup.TRICEPS, MuscleGroup.FOREARMS, MuscleGroup.ABS_CORE, MuscleGroup.GLUTES,
        MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES
    )

    fun mirrored(points: FloatArray): FloatArray = FloatArray(points.size) { i ->
        if (i % 2 == 0) VIEW_W - points[i] else points[i]
    }

    /** Full silhouette: left half down the outside, then the mirrored half back up. */
    val Silhouette: FloatArray by lazy {
        val right = mirrored(SilhouetteLeft)
        val pairs = right.size / 2
        val reversedRight = FloatArray(right.size)
        for (p in 0 until pairs) {
            reversedRight[p * 2] = right[(pairs - 1 - p) * 2]
            reversedRight[p * 2 + 1] = right[(pairs - 1 - p) * 2 + 1]
        }
        SilhouetteLeft + reversedRight
    }
}

/**
 * Front and back muscle map, shaded by how much each muscle group was trained.
 *
 * @param intensityByGroup 0..1 per group (0 = untrained). Groups missing from the map are idle.
 * @param selectedGroup group drawn with a highlight ring.
 * @param onSelectGroup when set, muscles are tappable; tapping empty space clears the selection.
 */
@Composable
fun MuscleAnatomyMap(
    intensityByGroup: Map<MuscleGroup, Float>,
    modifier: Modifier = Modifier,
    selectedGroup: MuscleGroup? = null,
    onSelectGroup: ((MuscleGroup?) -> Unit)? = null,
    showViewLabels: Boolean = true,
    gapColor: Color = MaterialTheme.colorScheme.surface
) {
    val accent = LocalSplitAccent.current.primary
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val bodyFill = if (darkTheme) Color(0xFF1F232B) else Color(0xFFEDF0F5)
    val idleMuscle = if (darkTheme) Color(0xFF2C323D) else Color(0xFFD5DBE5)

    val reveal = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(intensityByGroup) {
        if (!reducedMotion) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }
    }

    val worked = intensityByGroup.filterValues { it > 0f }.keys
    val description = if (worked.isEmpty()) {
        "Muscle map: no muscles trained in this period"
    } else {
        "Muscle map: trained " + AnatomyArt.MappedGroups.filter { it in worked }.joinToString { it.label }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        listOf("Front" to AnatomyArt.FrontRegions, "Back" to AnatomyArt.BackRegions).forEach { (title, regions) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(AnatomyArt.VIEW_W / AnatomyArt.VIEW_H)
                        .then(
                            if (onSelectGroup != null) {
                                Modifier.pointerInput(regions, selectedGroup) {
                                    detectTapGestures { tap ->
                                        val canvasSize = Size(size.width.toFloat(), size.height.toFloat())
                                        val hit = hitTest(regions, tap, canvasSize)
                                        onSelectGroup(if (hit == selectedGroup) null else hit)
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val (scale, origin) = fit(size)
                    drawSmoothShape(AnatomyArt.Silhouette, scale, origin, bodyFill, tension = 0.35f)
                    // Head
                    drawOval(
                        color = bodyFill,
                        topLeft = Offset(origin.x + 86f * scale, origin.y + 10f * scale),
                        size = Size(28f * scale, 36f * scale)
                    )
                    regions.forEach { region ->
                        val raw = intensityByGroup[region.group]?.coerceIn(0f, 1f) ?: 0f
                        val level = raw * reveal.value
                        val fill = if (raw <= 0f) {
                            idleMuscle
                        } else {
                            lerp(idleMuscle, accent, 0.30f + 0.70f * level)
                        }
                        val isSelected = region.group == selectedGroup
                        listOf(region.points, AnatomyArt.mirrored(region.points)).forEach { pts ->
                            val path = smoothPath(pts, scale, origin, tension = 0.5f)
                            drawPath(path, fill)
                            drawPath(
                                path,
                                color = gapColor,
                                style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                            )
                            if (isSelected) {
                                drawPath(
                                    path,
                                    color = accent,
                                    style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
                if (showViewLabels) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun fit(canvas: Size): Pair<Float, Offset> {
    val scale = minOf(canvas.width / AnatomyArt.VIEW_W, canvas.height / AnatomyArt.VIEW_H)
    val origin = Offset(
        (canvas.width - AnatomyArt.VIEW_W * scale) / 2f,
        (canvas.height - AnatomyArt.VIEW_H * scale) / 2f - 4f * scale
    )
    return scale to origin
}

private fun hitTest(regions: List<AnatomyRegion>, tap: Offset, canvas: Size): MuscleGroup? {
    val (scale, origin) = fit(canvas)
    val vx = (tap.x - origin.x) / scale
    val vy = (tap.y - origin.y) / scale
    // Taps on the mirrored half test against the left-half polygon.
    val lx = if (vx > AnatomyArt.VIEW_W / 2f) AnatomyArt.VIEW_W - vx else vx
    regions.forEach { region ->
        if (pointInPolygon(lx, vy, region.points)) return region.group
    }
    // Small forgiveness: nearest region centre within ~10 view units.
    var best: AnatomyRegion? = null
    var bestDist = 100f
    regions.forEach { region ->
        var cx = 0f
        var cy = 0f
        val n = region.points.size / 2
        for (i in 0 until n) {
            cx += region.points[i * 2]
            cy += region.points[i * 2 + 1]
        }
        cx /= n
        cy /= n
        val d = (cx - lx) * (cx - lx) + (cy - vy) * (cy - vy)
        if (d < bestDist) {
            bestDist = d
            best = region
        }
    }
    return best?.group
}

private fun pointInPolygon(x: Float, y: Float, pts: FloatArray): Boolean {
    var inside = false
    val n = pts.size / 2
    var j = n - 1
    for (i in 0 until n) {
        val xi = pts[i * 2]
        val yi = pts[i * 2 + 1]
        val xj = pts[j * 2]
        val yj = pts[j * 2 + 1]
        if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
            inside = !inside
        }
        j = i
    }
    return inside
}

/** Closed Catmull-Rom spline through the points, as cubic Beziers. */
private fun smoothPath(pts: FloatArray, scale: Float, origin: Offset, tension: Float): Path {
    val n = pts.size / 2
    fun px(i: Int) = origin.x + pts[((i % n + n) % n) * 2] * scale
    fun py(i: Int) = origin.y + pts[((i % n + n) % n) * 2 + 1] * scale
    val path = Path()
    path.moveTo(px(0), py(0))
    for (i in 0 until n) {
        val c1x = px(i) + (px(i + 1) - px(i - 1)) * tension / 3f
        val c1y = py(i) + (py(i + 1) - py(i - 1)) * tension / 3f
        val c2x = px(i + 1) - (px(i + 2) - px(i)) * tension / 3f
        val c2y = py(i + 1) - (py(i + 2) - py(i)) * tension / 3f
        path.cubicTo(c1x, c1y, c2x, c2y, px(i + 1), py(i + 1))
    }
    path.close()
    return path
}

private fun DrawScope.drawSmoothShape(
    pts: FloatArray,
    scale: Float,
    origin: Offset,
    color: Color,
    tension: Float
) {
    drawPath(smoothPath(pts, scale, origin, tension), color)
}
