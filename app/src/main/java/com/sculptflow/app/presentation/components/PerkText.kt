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

    /** Where a milestone stands, for its pop-up: how far away, or whether its treat is opened. */
    fun milestoneState(perk: BoyfriendPerk): String = when {
        perk.isClaimed -> "Opened and enjoyed"
        perk.isScratched && perk.savedForLater -> "Opened, saved for later"
        perk.isScratched -> "Opened, waiting for you"
        perk.isUnlocked -> "Earned! Not opened yet"
        else -> toGo(perk)
    }

    /** "8 more days in a row", "1 more gym day": what is left before this treat unlocks. */
    fun toGo(perk: BoyfriendPerk): String {
        val left = perk.remaining.coerceAtLeast(1)
        return when (perk.kind) {
            PerkKind.STREAK -> if (left == 1) "1 more day in a row" else "$left more days in a row"
            PerkKind.TOTAL_DAYS -> if (left == 1) "1 more gym day" else "$left more gym days"
            else -> "Not earned yet"
        }
    }

    /** The day it was earned or enjoyed, when the app knows it. */
    fun milestoneDate(perk: BoyfriendPerk): String? {
        val claimed = perk.claimedDateIso
        val earned = perk.unlockedDateIso
        return when {
            perk.isClaimed && claimed != null -> "Enjoyed ${date(claimed)}"
            perk.isUnlocked && earned != null -> "Earned ${date(earned)}"
            else -> null
        }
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
