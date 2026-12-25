package com.sculptflow.app.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sculptflow.app.designsystem.components.PerkHeadingFont
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.SculptChip
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.app.presentation.components.CuteButton
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind

/** "Days in a row" and "All gym days", on the Progress card and in the sheet alike. */
@Composable
internal fun RewardPathChips(path: PerkKind, onPath: (PerkKind) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SculptChip(label = "Days in a row", selected = path == PerkKind.STREAK, onClick = { onPath(PerkKind.STREAK) })
        SculptChip(label = "All gym days", selected = path == PerkKind.TOTAL_DAYS, onClick = { onPath(PerkKind.TOTAL_DAYS) })
    }
}

/** Under the card's three stops: opens the whole path. */
@Composable
internal fun SeeWholePathButton(treatCount: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SculptShapes.PillRadius)
            .clickable(role = Role.Button, onClickLabel = "Open the whole reward path", onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "See the whole path",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "  ·  $treatCount treats",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * The whole reward path, full height, opening scrolled to where she is now. Hearts and treats work
 * just as on the card: an earned treat opens its card, any heart opens the milestone pop-up.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RewardPathSheet(
    perks: List<BoyfriendPerk>,
    path: PerkKind,
    onPath: (PerkKind) -> Unit,
    cardIsOpen: Boolean,
    onOpen: (BoyfriendPerk) -> Unit,
    onHeart: (BoyfriendPerk) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Reward path",
                style = SculptText.SectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            RewardPathChips(path = path, onPath = onPath)
            key(path) {
                RewardTrail(
                    perks = perks.trail(path),
                    cardIsOpen = cardIsOpen,
                    onOpen = onOpen,
                    onHeart = onHeart,
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding()
                )
            }
        }
    }
}

/**
 * A small card for one milestone: what it takes, how far away it is, and whether its treat is
 * opened. A locked treat stays a secret here too.
 */
@Composable
internal fun MilestonePopup(perk: BoyfriendPerk, onOpenTreat: () -> Unit, onDismiss: () -> Unit) {
    val look = PerkLook.of(perk)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(look.card)
                .border(2.dp, look.foil, RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.Center) { PerkHeart(perk, look, 84.dp) }
            Text(
                text = PerkText.requirement(perk) + if (perk.round > 1) " · round ${perk.round}" else "",
                style = TextStyle(fontFamily = PerkHeadingFont, fontSize = 22.sp, lineHeight = 28.sp),
                color = look.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            if (perk.isScratched) {
                // Once opened it is hers to see again.
                Text(
                    text = perk.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = look.ink,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = PerkText.milestoneState(perk),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = look.deep,
                textAlign = TextAlign.Center
            )
            if (!perk.isUnlocked) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PerkBar(perk.progressFraction, look)
                    Text(
                        text = "${perk.progress} of ${perk.target}",
                        style = MaterialTheme.typography.labelMedium,
                        color = look.ink,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
            PerkText.milestoneDate(perk)?.let {
                Text(text = it, style = MaterialTheme.typography.labelMedium, color = look.ink)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (perk.isUnlocked) {
                    CuteButton(
                        text = if (perk.isReadyToScratch) "Scratch it" else "See treat",
                        container = look.deep,
                        content = Color.White,
                        edge = lerp(look.deep, Color.Black, 0.35f),
                        onClick = onOpenTreat
                    )
                }
                Text(
                    text = "Close",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = look.ink,
                    modifier = Modifier
                        .clip(SculptShapes.PillRadius)
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                )
            }
        }
    }
}
