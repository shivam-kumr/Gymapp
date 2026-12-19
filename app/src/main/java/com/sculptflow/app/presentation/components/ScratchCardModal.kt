package com.sculptflow.app.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.platform.PerkShareHelper
import com.sculptflow.domain.model.BoyfriendPerk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val GRID_COLS = 20
private const val GRID_ROWS = 10
private const val TOTAL_CELLS = GRID_COLS * GRID_ROWS
private const val REVEAL_THRESHOLD_CELLS = 130 // 65% continuous drag scratch required

private data class ScratchStroke(
    val start: Offset,
    val end: Offset
)

private data class ConfettiPiece(
    val angleRad: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val color: Color
)

/**
 * Custom perforated boutique pass shape with circular side tear notches at [notchYFraction].
 */
private class PerforatedTicketShape(
    private val cornerRadius: Dp = 26.dp,
    private val notchRadius: Dp = 14.dp,
    private val notchYFraction: Float = 0.68f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }
        val nr = with(density) { notchRadius.toPx() }
        val ny = size.height * notchYFraction

        val outer = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }
        val notches = Path().apply {
            addOval(Rect(Offset(0f, ny), nr))
            addOval(Rect(Offset(size.width, ny), nr))
        }
        val finalPath = Path().apply {
            op(outer, notches, PathOperation.Difference)
        }
        return Outline.Generic(finalPath)
    }
}

@Composable
fun ScratchCardModal(
    perk: BoyfriendPerk,
    onMarkScratched: (String) -> Unit,
    onToggleClaimed: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current

    var isRevealed by remember(perk.id) { mutableStateOf(perk.isScratched) }
    var showActionButtons by remember(perk.id) { mutableStateOf(perk.isScratched) }
    var foilSize by remember { mutableStateOf(IntSize.Zero) }
    val strokes = remember(perk.id) { mutableStateListOf<ScratchStroke>() }
    val clearedCells = remember(perk.id) { BooleanArray(TOTAL_CELLS) }
    var clearedCount by remember(perk.id) { mutableIntStateOf(0) }
    var lastHapticTime by remember { mutableLongStateOf(0L) }
    var tapNudgeCount by remember { mutableIntStateOf(0) }

    val ticketShape = remember {
        PerforatedTicketShape(cornerRadius = 26.dp, notchRadius = 13.dp, notchYFraction = 0.68f)
    }
    val scratchProgress by animateFloatAsState(
        targetValue = (clearedCount.toFloat() / REVEAL_THRESHOLD_CELLS.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "scratchPctAnim"
    )
    val nudgeScale = remember { Animatable(1f) }

    LaunchedEffect(tapNudgeCount) {
        if (tapNudgeCount > 0 && !reducedMotion && !isRevealed) {
            nudgeScale.snapTo(1f)
            nudgeScale.animateTo(0.97f, tween(70))
            nudgeScale.animateTo(1f, SculptMotion.bouncySpring())
        }
    }

    val badgePopScale = remember(perk.id) { Animatable(if (reducedMotion) 1f else 0.72f) }
    val cardEnterScale = remember(perk.id) { Animatable(if (reducedMotion) 1f else 0.90f) }
    val cardEnterAlpha = remember(perk.id) { Animatable(if (reducedMotion) 1f else 0f) }
    val confettiProgress = remember(perk.id) { Animatable(0f) }

    val confettiPieces = remember(perk.id) {
        val colors = listOf(
            Color(0xFFF472B6),
            Color(0xFFFBBF24),
            Color(0xFF34D399),
            Color(0xFFA78BFA),
            Color(0xFFFB7185)
        )
        List(44) { idx ->
            ConfettiPiece(
                angleRad = Random(idx * 19 + 3).nextFloat() * (Math.PI.toFloat() * 2f),
                speedFactor = 0.35f + Random(idx * 31).nextFloat() * 0.65f,
                radiusDp = 4f + Random(idx * 17).nextFloat() * 5f,
                color = colors[idx % colors.size]
            )
        }
    }

    LaunchedEffect(perk.id, reducedMotion) {
        if (!reducedMotion) {
            launch { badgePopScale.animateTo(1f, SculptMotion.bouncySpring()) }
            launch { cardEnterAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
            delay(80L)
            cardEnterScale.animateTo(1f, SculptMotion.gentleSpring())
        }
    }

    LaunchedEffect(isRevealed) {
        if (isRevealed) {
            onMarkScratched(perk.id)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            showActionButtons = true
            if (!reducedMotion) {
                confettiProgress.snapTo(0f)
                confettiProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_150, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val shimmerX = if (!isRevealed && !reducedMotion) {
        val t = rememberInfiniteTransition(label = "foilShimmer_${perk.id}")
        t.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "foilSheenX"
        ).value
    } else {
        -1f
    }

    fun markBrushAt(pt: Offset) {
        if (isRevealed || foilSize.width == 0 || foilSize.height == 0) return
        val nx = ((pt.x / foilSize.width) * GRID_COLS).toInt().coerceIn(0, GRID_COLS - 1)
        val ny = ((pt.y / foilSize.height) * GRID_ROWS).toInt().coerceIn(0, GRID_ROWS - 1)
        for (dx in -1..1) {
            for (dy in -1..1) {
                val cx = (nx + dx).coerceIn(0, GRID_COLS - 1)
                val cy = (ny + dy).coerceIn(0, GRID_ROWS - 1)
                val idx = cy * GRID_COLS + cx
                if (!clearedCells[idx]) {
                    clearedCells[idx] = true
                    clearedCount++
                }
            }
        }
    }

    fun recordSegment(start: Offset, end: Offset) {
        if (isRevealed || foilSize.width == 0 || foilSize.height == 0) return
        val dist = hypot((end.x - start.x).toDouble(), (end.y - start.y).toDouble()).toFloat()
        val steps = ceil((dist / 14f).toDouble()).toInt().coerceIn(1, 20)
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            markBrushAt(
                Offset(
                    x = start.x + (end.x - start.x) * t,
                    y = start.y + (end.y - start.y) * t
                )
            )
        }
        val now = System.currentTimeMillis()
        if (now - lastHapticTime > 48L) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            lastHapticTime = now
        }
        if (clearedCount >= REVEAL_THRESHOLD_CELLS) {
            isRevealed = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2B182C),
                            Color(0xFF140E18),
                            Color(0xFF0B090E)
                        )
                    )
                )
        ) {
            if (isRevealed && !reducedMotion && confettiProgress.value < 0.99f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val center = Offset(size.width * 0.5f, size.height * 0.42f)
                    val maxRadius = size.minDimension * 0.62f
                    val t = confettiProgress.value
                    val alpha = (1f - t).coerceIn(0f, 1f)
                    confettiPieces.forEach { p ->
                        val dist = maxRadius * p.speedFactor * t
                        val gravity = 220f * t * t
                        val x = center.x + cos(p.angleRad) * dist
                        val y = center.y + sin(p.angleRad) * dist + gravity
                        drawCircle(
                            color = p.color.copy(alpha = alpha),
                            radius = p.radiusDp.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.graphicsLayer {
                            scaleX = badgePopScale.value
                            scaleY = badgePopScale.value
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x33F472B6),
                        border = BorderStroke(1.dp, Color(0x66F9A8D4))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "MILESTONE REWARD",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFCE7F3),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${perk.streakTargetDays}-Day Gym Streak!",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isRevealed) {
                            "Your Boyfriend Perk Pass is unlocked — share it cleanly to WhatsApp or mark it claimed once redeemed."
                        } else {
                            "Rub your finger back and forth across the metallic foil until 65% is cleared."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE4D8E7),
                        textAlign = TextAlign.Center
                    )
                }

                // Luxury Perforated Ticket + Realistic Scratch Foil Overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(332.dp)
                        .graphicsLayer {
                            scaleX = cardEnterScale.value * nudgeScale.value
                            scaleY = cardEnterScale.value * nudgeScale.value
                            alpha = cardEnterAlpha.value
                        }
                        .clip(ticketShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF28192E),
                                    Color(0xFF1A1120),
                                    Color(0xFF23152A)
                                )
                            )
                        )
                        .drawWithContent {
                            drawContent()
                            val inset = 11.dp.toPx()
                            val notchY = size.height * 0.68f
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xAAF9A8D4),
                                        Color(0xCCFDE68A),
                                        Color(0xAAF472B6)
                                    )
                                ),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            drawLine(
                                color = Color(0x88F9A8D4),
                                start = Offset(18.dp.toPx(), notchY),
                                end = Offset(size.width - 18.dp.toPx(), notchY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        }
                ) {
                    // Editorial Revealed Pass Layout (Main Gift Face 68% + Detachable Stub 32%)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.68f)
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SCULPT & PEACH // PASS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp
                                    ),
                                    color = Color(0xFFF9A8D4)
                                )
                                Text(
                                    text = "NO. %03d".format(perk.streakTargetDays),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color(0xFFFDE68A)
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x2BF472B6),
                                    border = BorderStroke(1.dp, Color(0x66F9A8D4)),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = perk.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = perk.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = Color(0xFFE0D3E5),
                                    textAlign = TextAlign.Center,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                        }

                        // Lower Ticket Stub (32%)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.32f)
                                .padding(horizontal = 26.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "GIFT VOUCHER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFBFAEC6)
                                )
                                Text(
                                    text = perk.unlockedDateIso?.let { "Unlocked $it" } ?: "Unlocked Today",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (perk.isClaimed) {
                                    SculptPalette.SuccessGreen.copy(alpha = 0.24f)
                                } else {
                                    Color(0x33FBBF24)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (perk.isClaimed) Color(0x886EE7B7) else Color(0x88FDE68A)
                                )
                            ) {
                                Text(
                                    text = if (perk.isClaimed) "CLAIMED" else "VALID • REDEEM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = if (perk.isClaimed) Color(0xFF6EE7B7) else Color(0xFFFDE68A),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Brushed Metallic Rose-Gold Scratch Foil Layer
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isRevealed,
                        enter = fadeIn(),
                        exit = fadeOut(animationSpec = tween(420))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { foilSize = it }
                                .pointerInput(perk.id) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        val start = change.previousPosition
                                        val end = change.position
                                        strokes.add(ScratchStroke(start, end))
                                        recordSegment(start, end)
                                    }
                                }
                                .pointerInput(perk.id) {
                                    detectTapGestures {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        tapNudgeCount++
                                    }
                                }
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            ) {
                                if (size.width <= 1f || size.height <= 1f) return@Canvas
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFDAB4C6),
                                            Color(0xFFF5DFEA),
                                            Color(0xFFC999B0),
                                            Color(0xFFF2D6E4)
                                        )
                                    )
                                )
                                val step = 16.dp.toPx()
                                var x = -size.height
                                while (x < size.width + size.height) {
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.14f),
                                        start = Offset(x, 0f),
                                        end = Offset(x + size.height * 0.65f, size.height),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                    x += step
                                }
                                if (!reducedMotion && shimmerX in -0.3f..1.4f) {
                                    val cx = shimmerX * size.width
                                    val bw = size.width * 0.24f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.48f),
                                                Color.Transparent
                                            ),
                                            start = Offset(cx - bw, 0f),
                                            end = Offset(cx + bw, size.height)
                                        )
                                    )
                                }
                                val center = Offset(size.width * 0.5f, size.height * 0.42f)
                                drawCircle(
                                    color = Color(0xFF422138).copy(alpha = 0.18f),
                                    radius = 52.dp.toPx(),
                                    center = center
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.45f),
                                    radius = 52.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                                val brushPx = 38.dp.toPx()
                                strokes.forEach { stroke ->
                                    drawLine(
                                        color = Color.Transparent,
                                        start = stroke.start,
                                        end = stroke.end,
                                        strokeWidth = brushPx,
                                        cap = StrokeCap.Round,
                                        blendMode = BlendMode.Clear
                                    )
                                    drawCircle(
                                        color = Color.Transparent,
                                        radius = brushPx * 0.5f,
                                        center = stroke.end,
                                        blendMode = BlendMode.Clear
                                    )
                                }
                            }

                            if (strokes.size < 6) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 42.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFF4A1F3B),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(26.dp))
                                    Surface(
                                        shape = SculptShapes.PillRadius,
                                        color = Color(0xFF34182D).copy(alpha = 0.90f)
                                    ) {
                                        Text(
                                            text = if (tapNudgeCount > 0) {
                                                "Swipe across foil to scratch"
                                            } else {
                                                "Rub foil to scratch & reveal"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color(0xFFFCE7F3),
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Scratch Coverage Bar while Unrevealed
                if (!isRevealed) {
                    val pctDisplay = ((clearedCount.toFloat() / TOTAL_CELLS.toFloat()) * 100f)
                        .roundToInt()
                        .coerceIn(0, 100)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { scratchProgress },
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(6.dp)
                                .clip(SculptShapes.PillRadius),
                            color = Color(0xFFF9A8D4),
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                        Text(
                            text = if (pctDisplay == 0) {
                                "Scratch 65% of the foil to open"
                            } else {
                                "$pctDisplay% scratched (opens at 65%)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFDCCCE0)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showActionButtons,
                    enter = slideInVertically(
                        animationSpec = if (reducedMotion) tween(0) else SculptMotion.gentleSpring()
                    ) { it / 3 } + fadeIn(SculptMotion.normalTween(reducedMotion))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { PerkShareHelper.sharePerkTicket(context, perk) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF472B6),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Share Ticket to WhatsApp / Text",
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleClaimed(perk.id) },
                                border = BorderStroke(
                                    1.dp,
                                    if (perk.isClaimed) SculptPalette.SuccessGreen else Color(0xFFF9A8D4)
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (perk.isClaimed) Color(0xFF6EE7B7) else Color(0xFFF9A8D4),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (perk.isClaimed) "Claimed" else "Mark Claimed",
                                    color = if (perk.isClaimed) Color(0xFF6EE7B7) else Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Done",
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
