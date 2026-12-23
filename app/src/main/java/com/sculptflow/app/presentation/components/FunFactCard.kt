package com.sculptflow.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.PerkHeadingFont
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.designsystem.components.PerkNoteFont
import com.sculptflow.app.designsystem.components.drawGingham
import com.sculptflow.domain.model.FunComparisons
import com.sculptflow.domain.model.FunFact
import com.sculptflow.domain.model.FunMeasure
import com.sculptflow.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.roundToLong

/** "You've lifted 100,000 kg. That's about 16 elephants." Always light, like the perks. */
@Composable
fun FunFactCard(
    fact: FunFact,
    unit: WeightUnit,
    modifier: Modifier = Modifier,
    thisWorkoutOnly: Boolean = false,
    onAnother: (() -> Unit)? = null
) {
    val look = PerkLook.at(FunComparisons.items.indexOf(fact.item))
    val amount = when (fact.item.measure) {
        FunMeasure.WEIGHT_KG -> "${grouped(unit.fromKg(fact.total))} ${unit.suffix}"
        FunMeasure.CARDIO_MINUTES -> "${grouped(fact.total)} minutes of cardio"
    }
    val lead = when {
        fact.item.measure == FunMeasure.CARDIO_MINUTES -> "You've done $amount. That's about"
        thisWorkoutOnly -> "You just lifted $amount. That's about"
        else -> "You've lifted $amount. That's about"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .drawBehind { drawGingham(look) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(look.card, CircleShape)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center
        ) {
            Text(text = fact.item.emoji, fontSize = 38.sp, lineHeight = 46.sp)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .background(look.card, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = lead,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = look.ink
            )
            Text(
                text = fact.headline,
                style = TextStyle(fontFamily = PerkHeadingFont, fontSize = 19.sp, lineHeight = 25.sp),
                color = look.deep
            )
            Text(
                text = fact.item.quip,
                style = TextStyle(
                    fontFamily = PerkNoteFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 21.sp
                ),
                color = look.ink
            )
            if (onAnother != null) {
                CuteButton(
                    text = "Another one",
                    container = look.soft,
                    content = look.ink,
                    edge = look.foil,
                    onClick = onAnother,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )
            }
        }
    }
}

private fun grouped(value: Double): String = String.format(Locale.US, "%,d", value.roundToLong())
