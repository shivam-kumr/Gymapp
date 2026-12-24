package com.sculptflow.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class FunComparisonsTest {
    @Test
    fun `100,000 kg is about 16 elephants`() {
        assertEquals("16 elephants", FunComparisons.fact("elephant", 100_000.0, 0)?.headline)
    }

    @Test
    fun `big counts are rounded so they read easily`() {
        assertEquals("1,300 pizzas", FunComparisons.fact("pizza", 1_030.0, 0)?.headline)
    }

    @Test
    fun `every comparison is shown once before any comes back`() {
        val total = FunComparisons.candidates(100_000.0, 900).size
        assertTrue(total >= 25, "only $total comparisons")
        val seen = mutableListOf<String>()
        repeat(total) { seen += FunComparisons.pick(100_000.0, 900, seen)!!.item.id }
        assertEquals(total, seen.toSet().size)
        repeat(50) { assertNotEquals(seen.last(), FunComparisons.pick(100_000.0, 900, seen)!!.item.id) }
    }

    @Test
    fun `there is plenty of choice for one workout and for years of lifting`() {
        listOf(800.0, 2_500.0, 6_000.0, 50_000.0, 500_000.0, 2_000_000.0).forEach { kg ->
            val facts = FunComparisons.candidates(kg)
            assertTrue(facts.size >= 10, "$kg kg has only ${facts.size}")
            facts.forEach { fact ->
                assertTrue(fact.count >= 2)
                assertTrue(abs(fact.count * fact.item.size - kg) / kg <= 0.12, "$kg kg: ${fact.headline}")
            }
        }
    }

    @Test
    fun `nothing is shown before she lifted anything, and cardio needs cardio`() {
        assertNull(FunComparisons.pick(0.0, 0, emptyList()))
        assertFalse(FunComparisons.candidates(5_000.0, 0).any { it.item.measure == FunMeasure.CARDIO_MINUTES })
    }

    @Test
    fun `ids are unique and safe to store`() {
        val ids = FunComparisons.items.map { it.id }
        assertTrue(ids.size >= 200, "only ${ids.size}")
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(ids.size, FunComparisons.items.map { it.plural }.toSet().size)
        assertFalse(ids.any { ',' in it })
    }
}
