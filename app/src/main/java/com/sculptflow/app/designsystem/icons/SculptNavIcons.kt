package com.sculptflow.app.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** An outline icon for a resting tab and its solid twin for the selected tab, on one 24dp grid. */
data class NavIconPair(val outline: ImageVector, val filled: ImageVector)

/** Navigation icons drawn for this app: one stroke weight, round caps, soft corners. */
object SculptNavIcons {
    private const val STROKE = 1.8f

    val Train: NavIconPair by lazy {
        NavIconPair(
            outline = icon("TrainOutline") {
                stroke { roundRect(5.4f, 5.4f, 9f, 18.6f, 1.6f) }
                stroke { roundRect(15f, 5.4f, 18.6f, 18.6f, 1.6f) }
                stroke { line(9f, 12f, 15f, 12f) }
                stroke { line(2.4f, 9.6f, 2.4f, 14.4f) }
                stroke { line(21.6f, 9.6f, 21.6f, 14.4f) }
            },
            filled = icon("TrainFilled") {
                solid { roundRect(4.6f, 4.6f, 9.6f, 19.4f, 2.2f) }
                solid { roundRect(14.4f, 4.6f, 19.4f, 19.4f, 2.2f) }
                stroke(2.6f) { line(9.6f, 12f, 14.4f, 12f) }
                stroke(2.2f) { line(2.2f, 9.6f, 2.2f, 14.4f) }
                stroke(2.2f) { line(21.8f, 9.6f, 21.8f, 14.4f) }
            }
        )
    }

    val Calendar: NavIconPair by lazy {
        NavIconPair(
            outline = icon("CalendarOutline") {
                stroke { roundRect(3.6f, 4.8f, 20.4f, 20.6f, 4.2f) }
                stroke { line(3.6f, 9.8f, 20.4f, 9.8f) }
                stroke { line(8f, 2.8f, 8f, 6.2f) }
                stroke { line(16f, 2.8f, 16f, 6.2f) }
                solid { circle(15.7f, 15.4f, 1.6f) }
            },
            filled = icon("CalendarFilled") {
                solid {
                    moveTo(2.7f, 8.8f)
                    verticalLineTo(8.4f)
                    arcToRelative(4.6f, 4.6f, 0f, false, true, 4.6f, -4.6f)
                    horizontalLineTo(16.7f)
                    arcToRelative(4.6f, 4.6f, 0f, false, true, 4.6f, 4.6f)
                    verticalLineTo(8.8f)
                    close()
                }
                solid {
                    moveTo(2.7f, 10.6f)
                    horizontalLineTo(21.3f)
                    verticalLineTo(16.9f)
                    arcToRelative(4.6f, 4.6f, 0f, false, true, -4.6f, 4.6f)
                    horizontalLineTo(7.3f)
                    arcToRelative(4.6f, 4.6f, 0f, false, true, -4.6f, -4.6f)
                    close()
                    // Even-odd fill turns this into a cut-out marking today.
                    circle(15.7f, 15.9f, 1.9f)
                }
                stroke(2.2f) { line(8f, 2.6f, 8f, 5f) }
                stroke(2.2f) { line(16f, 2.6f, 16f, 5f) }
            }
        )
    }

    val Progress: NavIconPair by lazy {
        NavIconPair(
            outline = icon("ProgressOutline") {
                stroke { roundRect(3.4f, 13.2f, 7.4f, 20.6f, 1.7f) }
                stroke { roundRect(10f, 8.4f, 14f, 20.6f, 1.7f) }
                stroke { roundRect(16.6f, 3.4f, 20.6f, 20.6f, 1.7f) }
            },
            filled = icon("ProgressFilled") {
                solid { roundRect(2.6f, 12.4f, 7.8f, 21.4f, 2.2f) }
                solid { roundRect(9.4f, 7.6f, 14.6f, 21.4f, 2.2f) }
                solid { roundRect(16.2f, 2.6f, 21.4f, 21.4f, 2.2f) }
            }
        )
    }

    val More: NavIconPair by lazy {
        NavIconPair(
            outline = icon("MoreOutline") {
                stroke { roundRect(3.6f, 3.6f, 10.2f, 10.2f, 2.3f) }
                stroke { roundRect(13.8f, 3.6f, 20.4f, 10.2f, 2.3f) }
                stroke { roundRect(3.6f, 13.8f, 10.2f, 20.4f, 2.3f) }
                stroke { circle(17.1f, 17.1f, 3.3f) }
            },
            filled = icon("MoreFilled") {
                solid { roundRect(2.7f, 2.7f, 11f, 11f, 2.9f) }
                solid { roundRect(13f, 2.7f, 21.3f, 11f, 2.9f) }
                solid { roundRect(2.7f, 13f, 11f, 21.3f, 2.9f) }
                solid { circle(17.15f, 17.15f, 4.15f) }
            }
        )
    }

    private fun icon(name: String, content: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(content).build()

    private fun ImageVector.Builder.stroke(width: Float = STROKE, shape: PathBuilder.() -> Unit) {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = shape
        )
    }

    private fun ImageVector.Builder.solid(shape: PathBuilder.() -> Unit) {
        path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
            pathBuilder = shape
        )
    }

    private fun PathBuilder.line(x1: Float, y1: Float, x2: Float, y2: Float) {
        moveTo(x1, y1)
        lineTo(x2, y2)
    }

    private fun PathBuilder.roundRect(left: Float, top: Float, right: Float, bottom: Float, r: Float) {
        moveTo(left + r, top)
        horizontalLineTo(right - r)
        arcToRelative(r, r, 0f, false, true, r, r)
        verticalLineTo(bottom - r)
        arcToRelative(r, r, 0f, false, true, -r, r)
        horizontalLineTo(left + r)
        arcToRelative(r, r, 0f, false, true, -r, -r)
        verticalLineTo(top + r)
        arcToRelative(r, r, 0f, false, true, r, -r)
        close()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcToRelative(r, r, 0f, true, true, r * 2, 0f)
        arcToRelative(r, r, 0f, true, true, -r * 2, 0f)
        close()
    }
}
