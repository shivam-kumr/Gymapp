package com.sculptflow.app.presentation.progress

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.PerkHeadingFont
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.drawPeach
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind
import com.sculptflow.domain.model.nextToEarn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

private val NodeColumn = 96.dp
private val StopGap = 12.dp
private val PeachGap = 28.dp

/** How far the peach reaches above its stop's row (its 45 dp height, less the gap it stands in). */
private val PeachHeadroom = 26.dp

/** Fades the scrolled path at an edge only where there is more path that way. */
private val TrailFade = 40.dp

/** How many stops the Progress card shows; the whole path is in the reward path sheet. */
internal const val TRAIL_PREVIEW_STOPS = 3

/** How much of the last claimed stop still peeks out at the top. */
private const val PEEK = 0.55f

/**
 * The perks of one [kind] in the order she earns them. From earlier streak rounds only the ones she
 * hasn't claimed yet: the claimed ones are on the memory shelf.
 */
internal fun List<BoyfriendPerk>.trail(kind: PerkKind): List<BoyfriendPerk> {
    val perks = filter { it.kind == kind }
    val currentRound = perks.maxOfOrNull { it.round } ?: 1
    return perks.filter { it.round == currentRound || !it.isClaimed }.sortedWith(compareBy({ it.round }, { it.target }))
}

/**
 * The stop the path rests on: the first one that isn't claimed yet. An opened treat she is meant to
 * keep for later doesn't hold the path back.
 */
internal fun List<BoyfriendPerk>.restingStop(): Int =
    indexOfFirst { !it.isClaimed && !(it.savedForLater && it.isScratched) }.let { if (it < 0) lastIndex else it }

/**
 * The stops the Progress card shows: where the path rests now and the two after it, in full. The
 * rest of the path, both ways, is in the reward path sheet, so nothing on the card is ever cut off.
 */
internal fun List<BoyfriendPerk>.previewRange(): IntRange {
    if (isEmpty()) return IntRange.EMPTY
    val first = restingStop().coerceIn(0, lastIndex)
    return first..minOf(lastIndex, first + TRAIL_PREVIEW_STOPS - 1)
}

/**
 * The next few stops of the winding path, drawn exactly like the full path but with no scrolling:
 * earned ones on a coloured path, the peach where she is now, then dots.
 */
@Composable
internal fun RewardTrailPreview(
    perks: List<BoyfriendPerk>,
    onOpen: (BoyfriendPerk) -> Unit,
    onHeart: (BoyfriendPerk) -> Unit
) {
    val next = perks.nextToEarn()
    val range = perks.previewRange()
    // The peach stands above the stop she is on. On the card it gets its own room below the path
    // chips, so it never sits on top of them.
    val peachOnTop = !range.isEmpty() && perks[range.first].id == next?.id
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = if (peachOnTop) PeachHeadroom else 0.dp)
    ) {
        for (index in range) {
            val perk = perks[index]
            TrailStop(
                perk = perk,
                // Only the line between stops on the card is drawn, so it never runs off an edge.
                previous = if (index == range.first) null else perks[index - 1],
                following = if (index == range.last) null else perks[index + 1],
                nextId = next?.id,
                heartOnLeft = index % 2 == 0,
                modifier = Modifier,
                onOpen = { onOpen(perk) },
                onHeart = { onHeart(perk) }
            )
        }
    }
}

/**
 * The whole winding path, for the reward path sheet. It fills [modifier]'s height and scrolls.
 *
 * It opens on where she is now, with the last claimed stop peeking out above. Claiming a treat moves
 * it on once the card is closed.
 */
@Composable
internal fun RewardTrail(
    perks: List<BoyfriendPerk>,
    cardIsOpen: Boolean,
    onOpen: (BoyfriendPerk) -> Unit,
    onHeart: (BoyfriendPerk) -> Unit,
    modifier: Modifier = Modifier
) {
    val next = perks.nextToEarn()
    val scroll = rememberScrollState()
    val reducedMotion = LocalReducedMotion.current
    // Top and height of every stop, inside the scrolled path.
    val stops = remember { mutableStateMapOf<String, Pair<Float, Int>>() }
    val resting = perks.restingStop()
    val restingId = perks.getOrNull(resting)?.id
    val beforeId = perks.getOrNull(resting - 1)?.id
    var restedOn by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(restingId, cardIsOpen) {
        if (restingId == null || cardIsOpen || restedOn == restingId) return@LaunchedEffect
        val isFirst = restedOn == null
        // Let the card close first, so she sees the path move.
        if (!isFirst) delay(350)
        val target = snapshotFlow {
            val top = stops[restingId]?.first
            val peek = if (beforeId == null) 0f else stops[beforeId]?.second?.times(PEEK)
            if (top == null || peek == null || scroll.maxValue == Int.MAX_VALUE) null else (top - peek).roundToInt()
        }.filterNotNull().first()
        if (isFirst || reducedMotion) scroll.scrollTo(target) else scroll.animateScrollTo(target, tween(900))
        restedOn = restingId
    }

    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Fades only where there is more path to scroll to.
                val fade = TrailFade.toPx()
                val above = (scroll.value / fade).coerceIn(0f, 1f)
                val below = ((scroll.maxValue - scroll.value) / fade).coerceIn(0f, 1f)
                drawRect(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 1f - above), Color.Black), 0f, fade),
                    size = Size(size.width, fade),
                    blendMode = BlendMode.DstIn
                )
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Black, Color.Black.copy(alpha = 1f - below)), size.height - fade, size.height
                    ),
                    topLeft = Offset(0f, size.height - fade),
                    size = Size(size.width, fade),
                    blendMode = BlendMode.DstIn
                )
            }
            .verticalScroll(scroll)
            // Room for the peach above the first stop, inside the scrolled area so it isn't cut off.
            .padding(top = PeachHeadroom, bottom = 24.dp)
    ) {
        perks.forEachIndexed { index, perk ->
            TrailStop(
                perk = perk,
                previous = perks.getOrNull(index - 1),
                following = perks.getOrNull(index + 1),
                nextId = next?.id,
                heartOnLeft = index % 2 == 0,
                modifier = Modifier.onPlaced { stops[perk.id] = it.positionInParent().y to it.size.height },
                onOpen = { onOpen(perk) },
                onHeart = { onHeart(perk) }
            )
        }
    }
}

@Composable
private fun TrailStop(
    perk: BoyfriendPerk,
    previous: BoyfriendPerk?,
    following: BoyfriendPerk?,
    nextId: String?,
    heartOnLeft: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onHeart: () -> Unit
) {
    val look = PerkLook.of(perk)
    val isNext = perk.id == nextId
    val top = if (isNext) PeachGap else StopGap
    val bottom = if (following != null && following.id == nextId) PeachGap else StopGap
    val dots = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val interaction = remember(perk.id) { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val heartX = NodeColumn.toPx() / 2
                val x = if (heartOnLeft) heartX else size.width - heartX
                val y = (size.height + top.toPx() - bottom.toPx()) / 2
                if (previous != null || isNext) {
                    trailHalf(Offset(x, y), 0f, look.takeIf { perk.isUnlocked }, previous?.let(PerkLook::of), dots)
                }
                if (following != null) {
                    // The peach stands at the end of this half when the following perk is next.
                    trailHalf(Offset(x, y), size.height, look.takeIf { perk.isUnlocked }, PerkLook.of(following), dots)
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = top, bottom = bottom)
                .sculptPressScale(interaction, if (perk.isUnlocked) 0.97f else 1f)
                // An earned treat opens its card; a locked one says how far away it is.
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = if (perk.isUnlocked) onOpen else onHeart
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (heartOnLeft) TrailHeart(perk, look, isNext, onHeart)
            TrailLabel(perk, look, isNext, Modifier.weight(1f))
            if (!heartOnLeft) TrailHeart(perk, look, isNext, onHeart)
        }
        if (isNext) {
            Canvas(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-24).dp)
                    .size(width = 60.dp, height = 45.dp)
                    .semantics { contentDescription = "You are here" }
            ) { drawPeach(look, happy = true, topLeft = Offset.Zero, width = size.width) }
        }
    }
}

/** From the heart to the middle of the row's edge at [edgeY]: coloured when travelled, else dots. */
private fun DrawScope.trailHalf(heart: Offset, edgeY: Float, travelled: PerkLook?, neighbour: PerkLook?, dots: Color) {
    val middle = size.width / 2
    val path = Path().apply {
        moveTo(heart.x, heart.y)
        cubicTo(heart.x, edgeY, heart.x, edgeY, middle, edgeY)
    }
    if (travelled == null) {
        val style = Stroke(
            width = 7.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 15.dp.toPx()))
        )
        drawPath(path, dots, style = style)
        return
    }
    val brush = Brush.linearGradient(
        listOf(travelled.foilDark, lerp(travelled.foilDark, (neighbour ?: travelled).foilDark, 0.5f)),
        start = Offset(heart.x, 0f),
        end = Offset(middle, 0f)
    )
    drawPath(path, brush, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
    drawPath(
        path,
        Color.White.copy(alpha = 0.8f),
        style = Stroke(
            2.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 7.dp.toPx()))
        )
    )
}

@Composable
private fun TrailHeart(perk: BoyfriendPerk, look: PerkLook, isNext: Boolean, onHeart: () -> Unit) {
    val width: Dp = when {
        perk.isReadyToScratch || isNext -> 88.dp
        perk.isUnlocked -> 76.dp
        else -> 64.dp
    }
    val interaction = remember(perk.id) { MutableInteractionSource() }
    Box(
        Modifier
            .width(NodeColumn)
            .sculptPressScale(interaction, 0.92f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Show this milestone",
                onClick = onHeart
            ),
        contentAlignment = Alignment.Center
    ) { PerkHeart(perk, look, width) }
}

@Composable
private fun TrailLabel(perk: BoyfriendPerk, look: PerkLook, isNext: Boolean, modifier: Modifier) {
    val lit = perk.isUnlocked || isNext
    val small = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    Column(
        modifier = modifier
            .clip(PerkCardShape)
            .background(if (lit) look.background else look.soft)
            .border(2.dp, if (lit) look.foil else look.gingham, PerkCardShape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = PerkText.requirement(perk) + if (perk.round > 1) " · round ${perk.round}" else "",
            style = TextStyle(fontFamily = PerkHeadingFont, fontSize = 15.sp, lineHeight = 20.sp),
            color = look.ink
        )
        when {
            perk.isReadyToScratch -> Text(
                text = "Scratch me!",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier
                    .background(look.deep, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            perk.isUnlocked -> {
                Text(
                    text = perk.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = look.ink
                )
                Text(text = PerkText.status(perk), style = small, color = look.ink)
            }
            isNext -> {
                Text(text = "Your next secret treat", style = small, color = look.ink)
                PerkBar(perk.progressFraction, look)
                Text(text = "${perk.progress} of ${perk.target}", style = small, color = look.ink)
            }
            else -> Text(text = "Secret treat locked", style = small, color = look.ink)
        }
        if (perk.isUnlocked && !perk.isClaimed) {
            perk.unlockedDateIso?.let {
                Text(text = "Earned ${PerkText.date(it)}", style = small, color = look.ink)
            }
        }
    }
}
