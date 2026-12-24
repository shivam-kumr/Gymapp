package com.sculptflow.app.designsystem.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads bundled offline exercise form images (`assets/exercises/<folder>/0.jpg` or `1.jpg`),
 * falling back to [thumbnailUrl] (e.g. FITTR demo video thumbnail) via Coil, with a neutral
 * alpha inset outline per `make-interfaces-feel-better`.
 */
@Composable
fun ExerciseAssetImage(
    assetFolder: String,
    frameIndex: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    thumbnailUrl: String = ""
) {
    val context = LocalContext.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val assetPath = "exercises/$assetFolder/${frameIndex.coerceIn(0, 1)}.jpg"

    val bitmapState = produceState(
        initialValue = ExerciseFrameCache.peek(assetPath),
        key1 = assetFolder,
        key2 = frameIndex
    ) {
        value = if (assetFolder.isBlank()) null else ExerciseFrameCache.load(context, assetPath)
    }

    val outlineColor = if (darkTheme) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val shape = RoundedCornerShape(cornerRadius)

    val placeholderBg = if (darkTheme) {
        Color(0xFFF2E6D8).copy(alpha = 0.12f)
    } else {
        Color(0xFFF2E6D8)
    }
    val placeholderTint = if (darkTheme) {
        Color(0xFFF2E6D8).copy(alpha = 0.72f)
    } else {
        Color(0xFF6B5B4D)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(placeholderBg)
            .border(width = 1.dp, color = outlineColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = bitmapState.value,
            animationSpec = tween(if (reducedMotion) 0 else SculptMotion.CROSSFADE_DURATION_MS),
            label = "exerciseFrameCrossfade"
        ) { bitmap ->
            when {
                bitmap != null -> {
                    Image(
                        bitmap = bitmap,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                thumbnailUrl.isNotBlank() -> {
                    SubcomposeAsyncImage(
                        model = thumbnailUrl,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(placeholderBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = placeholderTint
                                )
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(placeholderBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = placeholderTint
                                )
                            }
                        }
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = contentDescription,
                        tint = placeholderTint
                    )
                }
            }
        }
    }
}

/**
 * Small in-memory cache of decoded exercise frames. Lists, the guide sheet and the live
 * workout screen show the same photos over and over; decoding each once keeps scrolling smooth
 * and lets the demo loop swap frames without a flash.
 */
object ExerciseFrameCache {
    private val cache = object : LruCache<String, ImageBitmap>(48) {}

    fun peek(assetPath: String): ImageBitmap? = cache.get(assetPath)

    suspend fun load(context: Context, assetPath: String): ImageBitmap? {
        cache.get(assetPath)?.let { return it }
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (decoded != null) cache.put(assetPath, decoded)
        return decoded
    }
}
