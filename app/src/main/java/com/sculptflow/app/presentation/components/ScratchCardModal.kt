package com.sculptflow.app.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.sculptflow.app.designsystem.components.HEART_HEIGHT_RATIO
import com.sculptflow.app.designsystem.components.HeartShape
import com.sculptflow.app.designsystem.components.PerkHeadingFont
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.PerkNoteFont
import com.sculptflow.app.designsystem.components.ScratchMask
import com.sculptflow.app.designsystem.components.drawFoil
import com.sculptflow.app.designsystem.components.drawGingham
import com.sculptflow.app.designsystem.components.drawHeart
import com.sculptflow.app.designsystem.components.drawHeartRim
import com.sculptflow.app.designsystem.components.drawHeartWindow
import com.sculptflow.app.designsystem.components.drawPeach
import com.sculptflow.app.designsystem.components.drawScallopedCard
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptHaptics
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.platform.PerkShareHelper
import com.sculptflow.domain.model.BoyfriendPerk
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The card opens by itself once this much of the heart is scratched. */
private const val REVEAL_FRACTION = 0.6f
private val BrushWidth = 46.dp
private val HeadingStyle = TextStyle(fontFamily = PerkHeadingFont, fontWeight = FontWeight.Normal)

@OptIn(ExperimentalLayoutApi::class)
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
    val look = PerkLook.of(perk)

    var isRevealed by remember(perk.id) { mutableStateOf(perk.isScratched) }
    var progress by remember(perk.id) { mutableFloatStateOf(0f) }
    // Counts openings, so every one gets its own burst of hearts.
    var openings by remember(perk.id) { mutableIntStateOf(0) }

    fun reveal() {
        if (isRevealed) return
        isRevealed = true
        openings++
        SculptHaptics.confirm(haptic)
        onMarkScratched(perk.id)
    }

    val cardScale = remember(perk.id) { Animatable(if (reducedMotion) 1f else 0.9f) }
    LaunchedEffect(perk.id, openings) {
        if (reducedMotion) return@LaunchedEffect
        if (openings > 0) cardScale.animateTo(1.05f, tween(130, easing = FastOutSlowInEasing))
        cardScale.animateTo(1f, SculptMotion.bouncySpring())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        // The card is always light, so the clock and icons above it have to be dark.
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawGingham(look) }
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedHeading(
                    text = PerkText.heading(perk),
                    look = look,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 52.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                        .size(48.dp)
                        .padding(4.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = look.ink)
                }
            }
            Text(
                text = when {
                    isRevealed -> "Yay, you earned this!"
                    progress > 0.35f -> "Almost there..."
                    progress > 0f -> "Ooh, keep going"
                    else -> "Rub the heart to see your treat"
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = look.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 2.dp, bottom = 8.dp)
                    .background(Color.White, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 98.dp, bottom = 20.dp)
                        .fillMaxWidth()
                        .drawBehind { drawScallopedCard(look, Offset.Zero, size) }
                        .padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HeartScratchArea(
                        perk = perk,
                        look = look,
                        isRevealed = isRevealed,
                        onProgress = { fraction ->
                            progress = fraction
                            if (fraction >= REVEAL_FRACTION) reveal()
                        },
                        modifier = Modifier
                            .widthIn(max = 256.dp)
                            .fillMaxWidth()
                            .aspectRatio(1f / HEART_HEIGHT_RATIO)
                    )
                    Text(
                        text = if (isRevealed) perk.title else "What could it be?",
                        style = HeadingStyle.copy(fontSize = 21.sp, lineHeight = 27.sp),
                        color = look.deep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        text = if (isRevealed) perk.subtitle else "A little something from your boyfriend",
                        style = TextStyle(
                            fontFamily = PerkNoteFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            lineHeight = 25.sp
                        ),
                        color = look.ink,
                        textAlign = TextAlign.Center,
                        minLines = 2,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .widthIn(max = 280.dp)
                    )
                    if (isRevealed) {
                        FlowRow(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CuteButton(
                                text = "Show him",
                                container = look.deep,
                                content = Color.White,
                                edge = lerp(look.deep, Color.Black, 0.35f),
                                onClick = { PerkShareHelper.sharePerkTicket(context, perk) }
                            )
                            CuteButton(
                                text = if (perk.isClaimed) "Undo claim" else "Mark claimed",
                                container = look.soft,
                                content = look.ink,
                                edge = look.foil,
                                onClick = { onToggleClaimed(perk.id) }
                            )
                        }
                    } else {
                        ScratchBar(fraction = (progress / REVEAL_FRACTION).coerceIn(0f, 1f), look = look)
                    }
                }

                BobbingPeach(look = look, happy = isRevealed, reducedMotion = reducedMotion)

                if (isRevealed && perk.isClaimed) {
                    ClaimedStamp(
                        look = look,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 116.dp)
                    )
                }
                HeartBurst(trigger = openings, modifier = Modifier.matchParentSize())
            }

            Text(
                text = if (isRevealed) "Scratch again" else "Open it for me",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline
                ),
                color = look.ink,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        if (isRevealed) {
                            progress = 0f
                            isRevealed = false
                        } else {
                            reveal()
                        }
                    }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun OutlinedHeading(text: String, look: PerkLook, modifier: Modifier = Modifier) {
    val style = HeadingStyle.copy(fontSize = 25.sp, lineHeight = 32.sp, textAlign = TextAlign.Center)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = style.copy(drawStyle = Stroke(width = 14f, join = StrokeJoin.Round)),
            color = Color.White,
            modifier = Modifier.clearAndSetSemantics { }
        )
        Text(text = text, style = style, color = look.deep)
    }
}

@Composable
private fun HeartScratchArea(
    perk: BoyfriendPerk,
    look: PerkLook,
    isRevealed: Boolean,
    onProgress: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val currentOnProgress by rememberUpdatedState(onProgress)

    Box(modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) {
            drawHeartWindow(look, perk.definitionId, Offset.Zero, size.width)
        }
        // Leaves the composition once open, so "Scratch again" starts with fresh foil.
        androidx.compose.animation.AnimatedVisibility(
            visible = !isRevealed,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(420))
        ) {
            val rubbed = remember { Path() }
            var rubs by remember { mutableIntStateOf(0) }
            var lastTick by remember { mutableLongStateOf(0L) }
            var mask by remember { mutableStateOf<ScratchMask?>(null) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(HeartShape)
                    .onSizeChanged { size ->
                        val brush = size.width * (BrushWidth.value / 270f)
                        mask = ScratchMask.forHeart(size.toSize(), brush / 2)
                        rubbed.reset()
                    }
                    .pointerInput(Unit) {
                        fun rub(from: Offset, to: Offset) {
                            val current = mask ?: return
                            rubbed.moveTo(from.x, from.y)
                            // A dot still needs some length to be painted.
                            rubbed.lineTo(to.x + 0.01f, to.y)
                            rubs++
                            current.rub(from, to)
                            val now = System.currentTimeMillis()
                            if (now - lastTick > 48L) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastTick = now
                            }
                            currentOnProgress(current.fraction)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            rub(down.position, down.position)
                            drag(down.id) { change ->
                                rub(change.previousPosition, change.position)
                                change.consume()
                            }
                        }
                    }
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawLabelledFoil(look, textMeasurer)
                if (rubs > 0) {
                    drawPath(
                        path = rubbed,
                        color = Color.Black,
                        style = Stroke(
                            width = size.width * (BrushWidth.value / 270f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        ),
                        blendMode = BlendMode.Clear
                    )
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) { drawHeartRim(look, Offset.Zero, size.width) }
    }
}

private fun DrawScope.drawLabelledFoil(look: PerkLook, textMeasurer: TextMeasurer) {
    drawFoil(look)
    val label = textMeasurer.measure("Scratch me", HeadingStyle.copy(fontSize = 17.sp))
    val pill = Size(label.size.width + 28.dp.toPx(), label.size.height + 14.dp.toPx())
    val pillTop = Offset((size.width - pill.width) / 2, size.height * 0.44f - pill.height / 2)
    drawRoundRect(Color.White, pillTop, pill, CornerRadius(pill.height / 2))
    drawText(
        label,
        color = look.deep,
        topLeft = pillTop + Offset(14.dp.toPx(), 7.dp.toPx())
    )
}

@Composable
private fun ScratchBar(fraction: Float, look: PerkLook) {
    val shown by animateFloatAsState(fraction, tween(120), label = "scratchBar")
    Box(
        modifier = Modifier
            .padding(top = 12.dp)
            .width(200.dp)
            .height(14.dp)
            .clip(CircleShape)
            .background(look.soft)
            .border(2.dp, look.foil, CircleShape)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(shown)
                .background(look.foilDark, CircleShape)
        )
    }
}

@Composable
internal fun CuteButton(
    text: String,
    container: Color,
    content: Color,
    edge: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .drawBehind {
                drawRoundRect(edge, Offset(0f, 4.dp.toPx()), size, CornerRadius(size.height / 2))
            }
            .offset(y = if (pressed) 3.dp else 0.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = HeadingStyle.copy(fontSize = 15.sp), color = content)
    }
}

@Composable
private fun BobbingPeach(look: PerkLook, happy: Boolean, reducedMotion: Boolean) {
    val bob = if (reducedMotion) null else {
        rememberInfiniteTransition(label = "peach").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (happy) 300 else 1_200, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "bob"
        )
    }
    Canvas(
        Modifier
            .size(width = 176.dp, height = 132.dp)
            .graphicsLayer { translationY = -5.dp.toPx() * (bob?.value ?: 0f) }
    ) {
        drawPeach(look, happy, Offset.Zero, size.width)
    }
}

@Composable
private fun ClaimedStamp(look: PerkLook, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 96.dp, height = 90.dp)
            .graphicsLayer { rotationZ = 14f },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawHeart(Offset.Zero, size.width, Color.White)
            drawHeart(Offset(size.width * 0.05f, size.width * 0.045f), size.width * 0.9f, look.deep)
        }
        Text(
            text = "Claimed",
            style = HeadingStyle.copy(fontSize = 14.sp),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(bottom = 10.dp)
        )
    }
}

/** Hearts flying out of the window when the card opens. Nothing with Reduced Motion. */
@Composable
private fun HeartBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger == 0 || LocalReducedMotion.current) return
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.animateTo(1f, tween(1_500, easing = LinearOutSlowInEasing))
    }
    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val center = Offset(size.width / 2, 98.dp.toPx() + 150.dp.toPx())
        val colors = listOf(Color(0xFFFF6F9F), Color(0xFFFFD257), Color(0xFFC9A8F5), Color.White)
        repeat(22) { i ->
            val angle = i / 22f * 2f * PI.toFloat()
            val reach = (120 + i % 4 * 35).dp.toPx() * t
            val width = (14 + i % 3 * 8).dp.toPx() * (0.3f + 0.8f * t)
            drawHeart(
                topLeft = center + Offset(cos(angle) * reach - width / 2, sin(angle) * reach - width / 2),
                width = width,
                color = colors[i % colors.size],
                alpha = if (t > 0.6f) (1f - t) / 0.4f else 1f
            )
        }
    }
}
