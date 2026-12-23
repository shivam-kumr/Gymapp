package com.sculptflow.app.presentation.progress

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.HEART_HEIGHT_RATIO
import com.sculptflow.app.designsystem.components.HeartShape
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.PerkHeadingFont
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.PerkNoteFont
import com.sculptflow.app.designsystem.components.SculptChip
import com.sculptflow.app.designsystem.components.SculptEmptyState
import com.sculptflow.app.designsystem.components.drawFoil
import com.sculptflow.app.designsystem.components.drawGingham
import com.sculptflow.app.designsystem.components.drawHeartRim
import com.sculptflow.app.designsystem.components.drawHeartWindow
import com.sculptflow.app.designsystem.components.drawPeach
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.app.presentation.components.CuteButton
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind
import com.sculptflow.domain.model.nextToEarn

private val PerkCardShape = RoundedCornerShape(24.dp)

@Composable
internal fun PerksTabContent(
    state: ProgressUiState,
    accentColor: Color,
    softAccentColor: Color,
    onSoftAccentColor: Color,
    onEvent: (ProgressEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Boyfriend perks",
                    style = SculptText.SectionTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                CountPill("${state.stats.currentStreakDays}d streak", softAccentColor, onSoftAccentColor)
                CountPill(
                    "${state.stats.totalGymDays} total",
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Every gym day counts. Days in a row earn extra treats.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.perks.isNotEmpty()) {
            NextTreatCard(perks = state.perks, onOpen = { onEvent(ProgressEvent.OpenScratchCard(it)) })
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(PerkWalletFilter.entries, key = { it.name }) { filter ->
                SculptChip(
                    label = filter.label,
                    selected = filter == state.perkWalletFilter,
                    onClick = { onEvent(ProgressEvent.SelectPerkWalletFilter(filter)) }
                )
            }
        }

        val shown = state.filteredPerks
        if (shown.isEmpty()) {
            LiquidGlassSurface(shape = SculptShapes.RowRadius, elevation = 3.dp) {
                SculptEmptyState(
                    icon = Icons.Rounded.CardGiftcard,
                    title = when (state.perkWalletFilter) {
                        PerkWalletFilter.READY -> "Nothing waiting right now"
                        PerkWalletFilter.REDEEMED -> "No treats claimed yet"
                        PerkWalletFilter.ALL -> "No treats yet"
                    },
                    message = when (state.perkWalletFilter) {
                        PerkWalletFilter.READY -> "Keep showing up, the next treat is on its way."
                        PerkWalletFilter.REDEEMED -> "Open a treat and mark it claimed once you got it."
                        PerkWalletFilter.ALL -> "They appear here after your first workout."
                    },
                    compact = true,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
        val streak = shown.filter { it.kind == PerkKind.STREAK }
        // Only the round she is in, plus treats from earlier rounds: newest round first.
        PerkRow("Days in a row", streak.sortedByDescending { it.round }, onEvent)
        PerkRow("All your gym days", shown.filter { it.kind == PerkKind.TOTAL_DAYS }, onEvent)
        PerkRow(
            "Surprises",
            shown.filter { it.kind == PerkKind.FIRST_GOAL || it.kind == PerkKind.RECORDS },
            onEvent
        )

        if (state.summary.achievements.isNotEmpty()) {
            Text(
                text = "Workout milestones",
                style = SculptText.SectionTitle,
                color = MaterialTheme.colorScheme.onBackground
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.summary.achievements.forEach { badge ->
                    AchievementRow(badge = badge, accentColor = accentColor)
                }
            }
        }
    }
}

@Composable
private fun CountPill(text: String, container: Color, content: Color) {
    Surface(shape = SculptShapes.PillRadius, color = container) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

/** The peach says what is waiting, or how far the next treat is. */
@Composable
private fun NextTreatCard(perks: List<BoyfriendPerk>, onOpen: (BoyfriendPerk) -> Unit) {
    val ready = perks.filter { it.isReadyToScratch }
    val next = perks.nextToEarn()
    val look = PerkLook.of(ready.firstOrNull() ?: next ?: perks.last())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PerkCardShape)
            .drawBehind { drawGingham(look) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(width = 108.dp, height = 84.dp)) {
            drawPeach(look, happy = ready.isNotEmpty() || next == null, topLeft = Offset.Zero, width = size.width)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(look.card)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    ready.size == 1 -> "A treat to open!"
                    ready.isNotEmpty() -> "${ready.size} treats to open!"
                    next != null -> "${PerkText.gymDays(next.remaining.coerceAtLeast(1))} to go"
                    else -> "You earned them all!"
                },
                style = TextStyle(fontFamily = PerkHeadingFont, fontSize = 17.sp, lineHeight = 22.sp),
                color = look.deep
            )
            if (ready.isNotEmpty()) {
                CuteButton(
                    text = "Scratch it",
                    container = look.deep,
                    content = Color.White,
                    edge = lerp(look.deep, Color.Black, 0.35f),
                    onClick = { onOpen(ready.first()) },
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            } else {
                Text(
                    text = if (next != null) "until your next secret treat" else "So proud of you.",
                    style = TextStyle(
                        fontFamily = PerkNoteFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 21.sp
                    ),
                    color = look.ink
                )
                if (next != null) PerkBar(next.progressFraction, look)
            }
        }
    }
}

@Composable
private fun PerkBar(fraction: Float, look: PerkLook) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(look.soft)
            .border(1.5.dp, look.foil, CircleShape)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(look.foilDark, CircleShape)
        )
    }
}

@Composable
private fun PerkRow(title: String, perks: List<BoyfriendPerk>, onEvent: (ProgressEvent) -> Unit) {
    if (perks.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = SculptText.CardTitle, color = MaterialTheme.colorScheme.onBackground)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items = perks, key = { it.id }) { perk ->
                PerkCard(perk = perk, onClick = { onEvent(ProgressEvent.OpenScratchCard(perk)) })
            }
        }
    }
}

/** A small scratch card: locked, waiting under glitter, or open with its treat. Always light. */
@Composable
private fun PerkCard(perk: BoyfriendPerk, onClick: () -> Unit) {
    val look = PerkLook.of(perk)
    val interaction = remember(perk.id) { MutableInteractionSource() }
    val pulse = if (perk.isReadyToScratch && !LocalReducedMotion.current) {
        rememberInfiniteTransition(label = "ready").animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulse"
        )
    } else {
        null
    }
    Column(
        modifier = Modifier
            .width(152.dp)
            .heightIn(min = 212.dp)
            .sculptPressScale(interaction, if (perk.isUnlocked) 0.95f else 1f)
            .clip(PerkCardShape)
            .background(look.card)
            .border(2.dp, if (perk.isUnlocked) look.foil else look.gingham, PerkCardShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = perk.isUnlocked,
                role = Role.Button,
                onClick = onClick
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = PerkText.requirement(perk),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = look.ink,
            maxLines = 1,
            modifier = Modifier
                .background(look.soft, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        )
        Box(
            modifier = Modifier
                .size(width = 96.dp, height = (96 * HEART_HEIGHT_RATIO).dp)
                .graphicsLayer {
                    scaleX = pulse?.value ?: 1f
                    scaleY = pulse?.value ?: 1f
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                perk.isReadyToScratch -> Canvas(Modifier.fillMaxSize().clip(HeartShape)) { drawFoil(look, scale = 0.5f) }
                perk.isUnlocked -> Canvas(Modifier.fillMaxSize()) {
                    drawHeartWindow(look, perk.definitionId, Offset.Zero, size.width)
                }
                else -> Box(Modifier.fillMaxSize().clip(HeartShape).background(look.soft))
            }
            Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = if (perk.isUnlocked) 1f else 0.35f }) {
                drawHeartRim(look, Offset.Zero, size.width)
            }
            if (!perk.isUnlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = look.foilDark,
                    modifier = Modifier.padding(bottom = 8.dp).size(24.dp)
                )
            }
        }
        Text(
            text = when {
                perk.isReadyToScratch -> "Scratch me!"
                perk.isUnlocked -> perk.title
                else -> "Secret treat locked"
            },
            style = if (perk.isUnlocked) {
                TextStyle(fontFamily = PerkHeadingFont, fontSize = 13.sp, lineHeight = 17.sp)
            } else {
                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            },
            color = if (perk.isUnlocked) look.deep else look.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!perk.isUnlocked) PerkBar(perk.progressFraction, look)
        Text(
            text = when {
                perk.isReadyToScratch -> "A surprise is waiting"
                perk.isUnlocked -> PerkText.status(perk)
                else -> "${perk.progress} of ${perk.target}" + if (perk.round > 1) " · round ${perk.round}" else ""
            },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = look.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
