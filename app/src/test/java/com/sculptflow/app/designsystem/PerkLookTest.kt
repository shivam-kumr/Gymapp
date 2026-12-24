package com.sculptflow.app.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.sculptflow.app.designsystem.components.PerkLook
import com.sculptflow.app.presentation.progress.onMemoryShelf
import com.sculptflow.app.presentation.progress.restingStop
import com.sculptflow.app.presentation.progress.trail
import com.sculptflow.app.presentation.progress.waitingSurprises
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.BoyfriendPerksCatalog
import com.sculptflow.domain.model.PerkKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PerkLookTest {
    private fun perks(round: Int = 1, claimed: Set<String> = emptySet()) = BoyfriendPerksCatalog.definitions.map {
        BoyfriendPerk(
            id = if (round == 1) it.id else "${it.id}@$round",
            kind = it.kind,
            target = it.target,
            title = it.defaultTitle,
            subtitle = it.defaultSubtitle,
            isUnlocked = it.id in claimed,
            isScratched = it.id in claimed,
            isClaimed = it.id in claimed,
            round = round,
            savedForLater = it.savedForLater,
            claimedDateIso = "2026-01-0${it.target % 9 + 1}".takeIf { _ -> it.id in claimed }
        )
    }

    @Test
    fun `every colour is used and neighbours differ`() {
        assertEquals(PerkLook.entries.toSet(), perks().map(PerkLook::of).toSet())
        (1..3).forEach { round ->
            listOf(PerkKind.STREAK, PerkKind.TOTAL_DAYS).forEach { kind ->
                perks(round).trail(kind).zipWithNext { a, b -> assertNotEquals(PerkLook.of(a), PerkLook.of(b)) }
            }
        }
    }

    @Test
    fun `text is readable in every colour`() {
        fun contrast(a: Color, b: Color): Float {
            val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
            return (light + 0.05f) / (dark + 0.05f)
        }
        PerkLook.entries.forEach { look ->
            assertTrue(contrast(Color.White, look.deep) >= 4.5f, "$look button ${contrast(Color.White, look.deep)}")
            assertTrue(contrast(look.card, look.deep) >= 4.4f, "$look heading ${contrast(look.card, look.deep)}")
            listOf(look.background, look.soft, look.card).forEach {
                assertTrue(contrast(it, look.ink) >= 7f, "$look text ${contrast(it, look.ink)}")
            }
        }
    }

    @Test
    fun `the path keeps unclaimed treats from earlier rounds and drops claimed ones`() {
        val earlier = perks(claimed = setOf("perk_streak_7")).filter { it.kind == PerkKind.STREAK }.take(2)
        val now = perks(round = 2).filter { it.kind == PerkKind.STREAK }
        assertEquals(listOf("perk_streak_15") + now.map { it.id }, (now + earlier).trail(PerkKind.STREAK).map { it.id })
    }

    @Test
    fun `the path rests on the first unclaimed stop`() {
        fun List<BoyfriendPerk>.restsOn() = trail(PerkKind.TOTAL_DAYS).let { it[it.restingStop()].id }
        assertEquals("perk_total_25", perks().restsOn())
        assertEquals("perk_total_50", perks(claimed = setOf("perk_total_25")).restsOn())
        // Opened but not claimed: it stays in view. Breakfast in bed is kept for later, so it doesn't.
        fun opened(id: String) = perks(claimed = setOf("perk_total_25", "perk_total_50", "perk_total_100"))
            .map { if (it.id == id) it.copy(isClaimed = false) else it }.restsOn()
        assertEquals("perk_total_100", opened("perk_total_100"))
        assertEquals("perk_total_150", opened("perk_total_50"))
        assertEquals("perk_total_365", perks(claimed = perks().map { it.id }.toSet()).restsOn())
    }

    @Test
    fun `claimed surprises move to the memory shelf`() {
        val all = perks(claimed = setOf("perk_total_25", "perk_total_50", "perk_first_goal"))
            .map { if (it.id == "perk_comeback") it.copy(isUnlocked = true) else it }
        assertEquals(setOf("perk_total_25", "perk_total_50", "perk_first_goal"), all.onMemoryShelf().map { it.id }.toSet())
        assertEquals(listOf("perk_comeback"), all.waitingSurprises().map { it.id })
    }
}
