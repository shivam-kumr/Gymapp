package com.sculptflow.app.presentation.components

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind

/** Every line that depends on how a perk is earned. */
object PerkText {
    fun gymDays(count: Int): String = if (count == 1) "1 gym day" else "$count gym days"

    /** Big line on the scratch card. */
    fun heading(perk: BoyfriendPerk): String = when (perk.kind) {
        PerkKind.STREAK -> "${perk.target} days in a row!"
        PerkKind.TOTAL_DAYS -> "${perk.target} gym days!"
        PerkKind.FIRST_GOAL -> "Goal reached!"
        PerkKind.RECORDS -> "${perk.target} new bests!"
    }

    /** Small line above a card on the Perks tab. */
    fun requirement(perk: BoyfriendPerk): String = when (perk.kind) {
        PerkKind.STREAK -> "${perk.target} in a row"
        PerkKind.TOTAL_DAYS -> "${perk.target} gym days"
        PerkKind.FIRST_GOAL -> "First goal"
        PerkKind.RECORDS -> "${perk.target} new bests"
    }

    fun status(perk: BoyfriendPerk): String = when {
        perk.isClaimed -> "Claimed"
        perk.savedForLater -> "Saved for later"
        else -> "Waiting for you"
    }

    fun shareMessage(perk: BoyfriendPerk): String {
        val earned = when (perk.kind) {
            PerkKind.STREAK -> "${perk.target} gym days in a row!"
            PerkKind.TOTAL_DAYS -> "${perk.target} gym days done!"
            PerkKind.FIRST_GOAL -> "I reached my first goal!"
            PerkKind.RECORDS -> "${perk.target} new personal bests!"
        }
        return "$earned I unlocked: ${perk.title}. Your turn to make it happen."
    }
}
