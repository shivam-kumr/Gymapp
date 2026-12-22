package com.sculptflow.app.designsystem.components

import com.sculptflow.app.designsystem.theme.SculptShapes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Turns an exercise's two bundled photos (start and finish position) into a short looping
 * "demo clip": hold the start, ease into the finish with a slow push-in, hold, ease back.
 * No video files are needed, it works offline, and it is the same component everywhere an
 * exercise is demonstrated (guide sheet, live workout), so the motion always feels alike.
 *
 * Tap toggles play/pause. With Reduced Motion on, it starts paused and cross-fades instantly.
 */
@Composable
fun ExerciseDemoLoop(
    assetFolder: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    thumbnailUrl: String = "",
    cornerRadius: Dp = 18.dp,
    autoPlay: Boolean = true,
    showPhaseLabel: Boolean = true
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val darkTheme = LocalDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)

    val startPath = "exercises/$assetFolder/0.jpg"
    val endPath = "exercises/$assetFolder/1.jpg"
    val startFrame by produceState(ExerciseFrameCache.peek(startPath), assetFolder) {
        value = if (assetFolder.isBlank()) null else ExerciseFrameCache.load(context, startPath)
    }
    val endFrame by produceState(ExerciseFrameCache.peek(endPath), assetFolder) {
        value = if (assetFolder.isBlank()) null else ExerciseFrameCache.load(context, endPath)
    }

    var isPlaying by remember(assetFolder) { mutableStateOf(autoPlay && !reducedMotion) }
    // 0f = start position fully visible, 1f = finish position fully visible.
    val blend = remember(assetFolder) { Animatable(0f) }
    val push = remember(assetFolder) { Animatable(1f) }

    LaunchedEffect(isPlaying, assetFolder, startFrame != null, endFrame != null) {
        if (!isPlaying || startFrame == null || endFrame == null) return@LaunchedEffect
        while (isActive) {
            delay(HOLD_MS)
            launch { push.animateTo(1.045f, tween((TRANSITION_MS + HOLD_MS).toInt(), easing = LinearEasing)) }
            blend.animateTo(1f, tween(TRANSITION_MS, easing = FastOutSlowInEasing))
            delay(HOLD_MS)
            launch { push.animateTo(1f, tween(TRANSITION_MS, easing = FastOutSlowInEasing)) }
            blend.animateTo(0f, tween(TRANSITION_MS, easing = FastOutSlowInEasing))
        }
    }

    val outline = if (darkTheme) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, outline, shape)
            .clickable(interactionSource = interaction, indication = null) {
                if (startFrame != null && endFrame != null) isPlaying = !isPlaying
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        val first = startFrame
        val second = endFrame
        when {
            first != null -> {
                DemoFrame(first, alpha = 1f, scale = push.value)
                if (second != null) {
                    DemoFrame(second, alpha = blend.value, scale = push.value)
                }
            }
            thumbnailUrl.isNotBlank() -> AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Icon(
                imageVector = Icons.Rounded.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }

        if (first != null && second != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(SculptShapes.PillRadius)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause demo" else "Play demo",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                if (showPhaseLabel) {
                    Text(
                        text = if (blend.value < 0.5f) "Start" else "Finish",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                PhaseDots(progress = blend.value)
            }
        }
    }
}

@Composable
private fun DemoFrame(bitmap: ImageBitmap, alpha: Float, scale: Float) {
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
    )
}

@Composable
private fun PhaseDots(progress: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .height(5.dp)
                .width((5 + 7 * (1f - progress)).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.45f + 0.55f * (1f - progress)))
        )
        Box(
            modifier = Modifier
                .height(5.dp)
                .width((5 + 7 * progress).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.45f + 0.55f * progress))
        )
    }
}

private const val HOLD_MS = 900L
private const val TRANSITION_MS = 650
