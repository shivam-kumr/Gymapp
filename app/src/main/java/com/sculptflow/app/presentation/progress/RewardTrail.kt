package com.sculptflow.app.presentation.progress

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind
import com.sculptflow.domain.model.nextToEarn

private val NodeColumn = 96.dp
private val StopGap = 12.dp
private val PeachGap = 28.dp

/**
 * The perks of one [kind] in the order she earns them. From earlier streak rounds only the ones she
 * hasn't claimed yet: the claimed ones are on the memory shelf.
 */
internal fun List<BoyfriendPerk>.trail(kind: PerkKind): List<BoyfriendPerk> {
    val perks = filter { it.kind == kind }
    val currentRound = perks.maxOfOrNull { it.round } ?: 1
    return perks.filter { it.round == currentRound || !it.isClaimed }.sortedWith(compareBy({ it.round }, { it.target }))
}

/** A winding path of rewards: earned ones on a coloured path, the peach where she is now, then dots. */
@Composable
internal fun RewardTrail(perks: List<BoyfriendPerk>, onOpen: (BoyfriendPerk) -> Unit) {
    val next = perks.nextToEarn()
    Column(Modifier.fillMaxWidth()) {
        perks.forEachIndexed { index, perk ->
            TrailStop(
                perk = perk,
                previous = perks.getOrNull(index - 1),
                following = perks.getOrNull(index + 1),
                nextId = next?.id,
                heartOnLeft = index % 2 == 0,
                onOpen = { onOpen(perk) }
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
    onOpen: () -> Unit
) {
    val look = PerkLook.of(perk)
    val isNext = perk.id == nextId
    val top = if (isNext) PeachGap else StopGap
    val bottom = if (following != null && following.id == nextId) PeachGap else StopGap
    val dots = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val interaction = remember(perk.id) { MutableInteractionSource() }

    Box(
        modifier = Modifier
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
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = perk.isUnlocked,
                    role = Role.Button,
                    onClick = onOpen
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (heartOnLeft) TrailHeart(perk, look, isNext)
            TrailLabel(perk, look, isNext, Modifier.weight(1f))
            if (!heartOnLeft) TrailHeart(perk, look, isNext)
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
private fun TrailHeart(perk: BoyfriendPerk, look: PerkLook, isNext: Boolean) {
    val width: Dp = when {
        perk.isReadyToScratch || isNext -> 88.dp
        perk.isUnlocked -> 76.dp
        else -> 64.dp
    }
    Box(Modifier.width(NodeColumn), contentAlignment = Alignment.Center) { PerkHeart(perk, look, width) }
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
