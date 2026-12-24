package com.sculptflow.app.presentation.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.PerkNoteFont
import com.sculptflow.app.designsystem.components.drawGingham
import com.sculptflow.app.designsystem.components.drawHeart
import com.sculptflow.app.designsystem.components.drawTreat
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.domain.model.BoyfriendPerk

private const val PER_SHELF = 3

/** Claimed treats and surprises, newest first. */
internal fun List<BoyfriendPerk>.onMemoryShelf(): List<BoyfriendPerk> =
    filter { it.isClaimed }
        .sortedByDescending { it.claimedDateIso ?: it.unlockedDateIso.orEmpty() }

/** Surprises she still has to open or claim: unopened first, then newest first. */
internal fun List<BoyfriendPerk>.waitingSurprises(): List<BoyfriendPerk> =
    filter { it.isSurprise && it.isUnlocked && !it.isClaimed }
        .sortedWith(compareByDescending<BoyfriendPerk> { it.isReadyToScratch }.thenByDescending { it.unlockedDateIso.orEmpty() })

@Composable
internal fun MemoryShelf(claimed: List<BoyfriendPerk>, onOpen: (BoyfriendPerk) -> Unit) {
    val look = PerkLook.at(claimed.size)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PerkCardShape)
            .drawBehind { drawGingham(look) }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        claimed.chunked(PER_SHELF).ifEmpty { listOf(emptyList()) }.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        // One plank behind the whole row, right under the treats.
                        val y = TreatHeight.toPx()
                        val plank = Size(size.width, 9.dp.toPx())
                        drawRect(look.foilDark, Offset(0f, y), plank)
                        drawRect(look.foil, Offset(0f, y), Size(plank.width, 4.dp.toPx()))
                    },
                verticalAlignment = Alignment.Top
            ) {
                repeat(PER_SHELF) { slot ->
                    val perk = row.getOrNull(slot)
                    if (perk != null) {
                        ShelfTreat(perk, look, Modifier.weight(1f)) { onOpen(perk) }
                    } else {
                        Canvas(Modifier.weight(1f).height(TreatHeight)) {
                            val width = 34.dp.toPx()
                            drawHeart(
                                Offset((size.width - width) / 2, size.height - width - 4.dp.toPx()),
                                width, look.foil, alpha = 0.45f
                            )
                        }
                    }
                }
            }
        }
        if (claimed.isEmpty()) {
            Text(
                text = "Mark a treat as claimed and it moves in here, with the date.",
                style = TextStyle(
                    fontFamily = PerkNoteFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 21.sp
                ),
                color = look.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(look.card, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

private val TreatHeight = 76.dp

@Composable
private fun ShelfTreat(perk: BoyfriendPerk, look: PerkLook, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.height(TreatHeight), contentAlignment = Alignment.BottomCenter) {
            Canvas(Modifier.size(72.dp)) {
                drawTreat(perk.definitionId, Offset(0f, 3.dp.toPx()), size.width)
            }
        }
        Column(
            modifier = Modifier
                .padding(start = 3.dp, end = 3.dp, top = 14.dp)
                .fillMaxWidth()
                .background(look.card, RoundedCornerShape(12.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = perk.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = look.ink,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = perk.claimedDateIso?.let(PerkText::date)
                    ?: perk.unlockedDateIso?.let { "Earned ${PerkText.date(it)}" }.orEmpty(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = look.ink,
                textAlign = TextAlign.Center
            )
        }
    }
}
