package com.sculptflow.app.presentation.components

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Every line that depends on how a perk is earned. */
object PerkText {
    fun gymDays(count: Int): String = if (count == 1) "1 gym day" else "$count gym days"

    /** Big line on the scratch card. */
    fun heading(perk: BoyfriendPerk): String = when (perk.kind) {
        PerkKind.STREAK -> "${perk.target} days in a row!"
        PerkKind.TOTAL_DAYS -> "${perk.target} gym days!"
        PerkKind.FIRST_GOAL -> "Goal reached!"
        PerkKind.RECORDS -> "${perk.target} new bests!"
        PerkKind.COMEBACK -> "Welcome back!"
        PerkKind.BIRTHDAY -> "Happy birthday!"
        PerkKind.TOTAL_LIFTED_KG -> "${kilos(perk)} lifted!"
    }

    /** Small line above a card on the Perks tab. */
    fun requirement(perk: BoyfriendPerk): String = when (perk.kind) {
        PerkKind.STREAK -> "${perk.target} in a row"
        PerkKind.TOTAL_DAYS -> "${perk.target} gym days"
        PerkKind.FIRST_GOAL -> "First goal"
        PerkKind.RECORDS -> "${perk.target} new bests"
        PerkKind.COMEBACK -> "Comeback"
        PerkKind.BIRTHDAY -> "Birthday ${perk.unlockedDateIso.orEmpty().take(4)}".trim()
        PerkKind.TOTAL_LIFTED_KG -> kilos(perk)
    }

    private fun kilos(perk: BoyfriendPerk) = String.format(Locale.US, "%,d kg", perk.target)

    fun status(perk: BoyfriendPerk): String = when {
        perk.isClaimed -> perk.claimedDateIso?.let { "Claimed ${date(it)}" } ?: "Claimed"
        perk.savedForLater -> "Saved for later"
        else -> "Waiting for you"
    }

    /** With the year, because these stay around as memories. */
    fun date(iso: String): String = runCatching {
        LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    }.getOrDefault(iso)

    fun shareMessage(perk: BoyfriendPerk): String {
        val earned = when (perk.kind) {
            PerkKind.STREAK -> "${perk.target} gym days in a row!"
            PerkKind.TOTAL_DAYS -> "${perk.target} gym days done!"
            PerkKind.FIRST_GOAL -> "I reached my first goal!"
            PerkKind.RECORDS -> "${perk.target} new personal bests!"
            PerkKind.COMEBACK -> "I'm back at the gym!"
            PerkKind.BIRTHDAY -> "I trained on my birthday!"
            PerkKind.TOTAL_LIFTED_KG -> "I've lifted ${kilos(perk)}!"
        }
        return "$earned I unlocked: ${perk.title}. Your turn to make it happen."
    }
}
