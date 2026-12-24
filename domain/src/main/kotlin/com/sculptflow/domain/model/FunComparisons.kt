package com.sculptflow.domain.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.random.Random

/** What a [FunItem] is measured against. */
enum class FunMeasure { WEIGHT_KG, CARDIO_MINUTES }

data class FunItem(
    val id: String,
    val emoji: String,
    val plural: String,
    /** Kilos or minutes for one of them; typical real-world values. */
    val size: Double,
    val quip: String,
    val measure: FunMeasure = FunMeasure.WEIGHT_KG
)

/** "16 elephants": how many of [item] fit in [total] kilos or minutes. */
data class FunFact(val item: FunItem, val total: Double) {
    val count: Long = roundForReading(total / item.size)

    val headline: String
        get() = "${String.format(Locale.US, "%,d", count)} ${item.plural}"

    private fun roundForReading(value: Double): Long {
        if (value < 100) return value.roundToLong()
        // Two leading digits: "about 1,300 pizzas", not "about 1,287".
        val step = 10.0.pow(value.toLong().toString().length - 2)
        return ((value / step).roundToLong() * step).roundToLong()
    }
}

/** Turns lifted kilos and cardio minutes into things that are fun to picture. */
object FunComparisons {
    val items: List<FunItem> = funItems

    /** Everything that gives a number that is easy to picture and honest once rounded. */
    fun candidates(volumeKg: Double, cardioMinutes: Int = 0): List<FunFact> = items
        .map { of(it, volumeKg, cardioMinutes) }
        .filter { fact ->
            val exact = fact.total / fact.item.size
            fact.count in 2..MAX_COUNT && abs(fact.count - exact) / exact <= MAX_ROUNDING
        }

    /**
     * A random fact whose item isn't in [seen] yet. Once all of them were shown it starts over, but
     * never with the last one again. Null when there is too little to compare.
     */
    fun pick(volumeKg: Double, cardioMinutes: Int, seen: List<String>, random: Random = Random): FunFact? {
        val all = candidates(volumeKg, cardioMinutes)
        return all.filter { it.item.id !in seen }.randomOrNull(random)
            ?: all.filter { it.item.id != seen.lastOrNull() }.randomOrNull(random)
            ?: all.firstOrNull()
    }

    /** The same comparison with today's numbers, so it doesn't vanish when she logs a set. */
    fun fact(itemId: String, volumeKg: Double, cardioMinutes: Int): FunFact? =
        items.firstOrNull { it.id == itemId }?.let { of(it, volumeKg, cardioMinutes) }?.takeIf { it.count > 0 }

    private fun of(item: FunItem, volumeKg: Double, cardioMinutes: Int) = FunFact(
        item, if (item.measure == FunMeasure.WEIGHT_KG) volumeKg else cardioMinutes.toDouble()
    )

    private const val MAX_COUNT = 5_000L
    private const val MAX_ROUNDING = 0.12
}
