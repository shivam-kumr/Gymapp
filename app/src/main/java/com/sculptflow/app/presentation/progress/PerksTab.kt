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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.HEART_HEIGHT_RATIO
import com.sculptflow.app.designsystem.components.HeartShape
import com.sculptflow.app.designsystem.components.PerkHeadingFont
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.PerkNoteFont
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
import com.sculptflow.app.presentation.components.FunFactCard
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind
import com.sculptflow.domain.model.nextToEarn

internal val PerkCardShape = RoundedCornerShape(24.dp)

/** Two and a bit fit on her phone, so it's clear the row goes on. */
private val SurpriseWidth = 148.dp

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

        // A different comparison every time she opens this tab.
        val hasNumbers = state.summary.totalVolumeKg > 0 || state.summary.totalCardioMinutes > 0
        LaunchedEffect(hasNumbers) {
            if (hasNumbers) onEvent(ProgressEvent.ShowAnotherFunFact)
        }
        state.funFact?.let { fact ->
            FunFactCard(
                fact = fact,
                unit = state.weightUnit,
                onAnother = { onEvent(ProgressEvent.ShowAnotherFunFact) }
            )
        }

        val openPerk: (BoyfriendPerk) -> Unit = { onEvent(ProgressEvent.OpenScratchCard(it)) }
        // The milestone pop-up keeps the id, so it always shows the perk as it is now.
        var milestoneId by rememberSaveable { mutableStateOf<String?>(null) }
        var showWholePath by rememberSaveable { mutableStateOf(false) }
        val showMilestone: (BoyfriendPerk) -> Unit = { milestoneId = it.id }
        if (state.perks.isNotEmpty()) {
            // Starts on the path with the closest treat.
            var chosenPath by rememberSaveable { mutableStateOf<PerkKind?>(null) }
            val path = chosenPath ?: state.perks.nextToEarn()?.kind ?: PerkKind.STREAK
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PerkSectionTitle("Reward path")
                RewardPathChips(path = path, onPath = { chosenPath = it })
                key(path) {
                    RewardTrailPreview(
                        perks = state.perks.trail(path),
                        onOpen = openPerk,
                        onHeart = showMilestone
                    )
                }
                SeeWholePathButton(
                    treatCount = state.perks.trail(path).size,
                    onClick = { showWholePath = true }
                )
            }
            if (showWholePath) {
                RewardPathSheet(
                    perks = state.perks,
                    path = path,
                    onPath = { chosenPath = it },
                    cardIsOpen = state.activeScratchPerk != null || milestoneId != null,
                    onOpen = openPerk,
                    onHeart = showMilestone,
                    onDismiss = { showWholePath = false }
                )
            }
        }
        milestoneId?.let { id ->
            val perk = state.perks.firstOrNull { it.id == id }
            if (perk == null) {
                // It left the list (a restore, say): just close the pop-up.
                LaunchedEffect(id) { milestoneId = null }
            } else {
                MilestonePopup(
                    perk = perk,
                    onOpenTreat = {
                        milestoneId = null
                        openPerk(perk)
                    },
                    onDismiss = { milestoneId = null }
                )
            }
        }

        val surprises = state.perks.waitingSurprises()
        if (surprises.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PerkSectionTitle("Surprises")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    surprises.forEach { perk ->
                        key(perk.id) {
                            SurpriseCard(perk, Modifier.width(SurpriseWidth).fillMaxHeight()) { openPerk(perk) }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PerkSectionTitle("Memory shelf")
            MemoryShelf(claimed = state.perks.onMemoryShelf(), onOpen = openPerk)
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
        Canvas(Modifier.size(width = 92.dp, height = 72.dp)) {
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
internal fun PerkBar(fraction: Float, look: PerkLook) {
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
private fun PerkSectionTitle(text: String) {
    Text(text = text, style = SculptText.SectionTitle, color = MaterialTheme.colorScheme.onBackground)
}

/** The heart of a perk: locked, waiting under glitter (it pulses), or open with its treat. */
@Composable
internal fun PerkHeart(perk: BoyfriendPerk, look: PerkLook, width: Dp) {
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
    Box(
        modifier = Modifier
            .size(width = width, height = width * HEART_HEIGHT_RATIO)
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
            else -> Box(Modifier.fillMaxSize().clip(HeartShape).background(look.foilLight))
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = if (perk.isUnlocked) 1f else 0.4f }) {
            drawHeartRim(look, Offset.Zero, size.width)
        }
        if (!perk.isUnlocked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = look.deep,
                modifier = Modifier.padding(bottom = 6.dp).size(width * 0.27f)
            )
        }
    }
}

/** Only exists once it is earned: under glitter first, then open with its treat. */
@Composable
private fun SurpriseCard(perk: BoyfriendPerk, modifier: Modifier, onClick: () -> Unit) {
    val look = PerkLook.of(perk)
    val interaction = remember(perk.id) { MutableInteractionSource() }
    Column(
        modifier = modifier
            .sculptPressScale(interaction, 0.95f)
            .clip(PerkCardShape)
            .background(look.background)
            .border(2.dp, look.foil, PerkCardShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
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
            modifier = Modifier
                .background(look.card, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        )
        PerkHeart(perk, look, 96.dp)
        Text(
            text = if (perk.isReadyToScratch) "Scratch me!" else perk.title,
            style = TextStyle(fontFamily = PerkHeadingFont, fontSize = 13.sp, lineHeight = 17.sp),
            color = look.ink,
            textAlign = TextAlign.Center,
            minLines = 2
        )
        Text(
            text = if (perk.isReadyToScratch) "A surprise is waiting" else PerkText.status(perk),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = look.ink,
            textAlign = TextAlign.Center
        )
    }
}
