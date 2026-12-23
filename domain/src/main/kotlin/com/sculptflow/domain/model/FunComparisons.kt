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
    val items: List<FunItem> = listOf(
        FunItem("elephant", "🐘", "elephants", 6_200.0, "And not one of them said thank you."),
        FunItem("t_rex", "🦖", "T. rexes", 8_000.0, "Tiny arms. They could never."),
        FunItem("blue_whale", "🐋", "blue whales", 140_000.0, "The biggest animal ever. You moved it."),
        FunItem("humpback", "🐳", "humpback whales", 30_000.0, "They would sing about you."),
        FunItem("giraffe", "🦒", "giraffes", 1_200.0, "Neck day is going great."),
        FunItem("hippo", "🦛", "hippos", 1_500.0, "Grumpy ones, too."),
        FunItem("rhino", "🦏", "rhinos", 2_300.0, "Please keep them off the gym floor."),
        FunItem("polar_bear", "🐻‍❄️", "polar bears", 450.0, "Very cool of you."),
        FunItem("panda", "🐼", "pandas", 100.0, "They nap. You lift."),
        FunItem("tiger", "🐯", "tigers", 200.0, "Who is the fierce one now?"),
        FunItem("lion", "🦁", "lions", 190.0, "The whole pride is impressed."),
        FunItem("gorilla", "🦍", "gorillas", 160.0, "They asked for your routine."),
        FunItem("unicorn", "🦄", "unicorns", 500.0, "Weighed as horses. Glitter not included."),
        FunItem("cow", "🐮", "cows", 600.0, "Holy moo."),
        FunItem("camel", "🐫", "camels", 500.0, "You got over every hump."),
        FunItem("dolphin", "🐬", "dolphins", 200.0, "Flips and all."),
        FunItem("kangaroo", "🦘", "kangaroos", 55.0, "Never skipped a leg day either."),
        FunItem("penguin", "🐧", "emperor penguins", 30.0, "Waddle waddle, wow."),
        FunItem("golden", "🐶", "golden retrievers", 30.0, "All of them very good."),
        FunItem("cat", "🐱", "cats", 4.5, "Every one of them pretends not to care."),
        FunItem("koala", "🐨", "koalas", 10.0, "Clinging on tight."),
        FunItem("bus", "🚌", "double-decker buses", 12_000.0, "Next stop: stronger."),
        FunItem("fire_engine", "🚒", "fire engines", 15_000.0, "Because you are on fire."),
        FunItem("small_car", "🚗", "small cars", 1_000.0, "Who needs a tow truck?"),
        FunItem("auto", "🛺", "auto rickshaws", 350.0, "And you didn't even haggle."),
        FunItem("scooter", "🛵", "scooters", 110.0, "Beep beep, strong girl coming."),
        FunItem("jumbo_jet", "✈️", "empty jumbo jets", 180_000.0, "Ready for take-off."),
        FunItem("space_shuttle", "🚀", "space shuttles", 78_000.0, "Out of this world."),
        FunItem("big_ben", "🔔", "Big Ben bells", 13_700.0, "Bong. That's the sound of gains."),
        FunItem("liberty", "🗽", "Statues of Liberty", 204_000.0, "She holds a torch. You hold more."),
        FunItem("piano", "🎹", "grand pianos", 480.0, "Music to my ears."),
        FunItem("bathtub", "🛁", "full bathtubs", 300.0, "You earned the bubbles."),
        FunItem("fridge", "🧊", "fridges", 90.0, "Snacks inside, I hope."),
        FunItem("washer", "🧺", "washing machines", 70.0, "Laundry still isn't done though."),
        FunItem("sofa", "🛋️", "sofas", 50.0, "Now go lie down on one."),
        FunItem("suitcase", "🧳", "packed suitcases", 23.0, "Pack for a weekend and it's still this many."),
        FunItem("wedding_cake", "🎂", "wedding cakes", 10.0, "No reason. Just a thought."),
        FunItem("watermelon", "🍉", "watermelons", 8.0, "Summer is sorted."),
        FunItem("bowling_ball", "🎳", "bowling balls", 6.0, "Strike!"),
        FunItem("pizza", "🍕", "pizzas", 0.8, "I'd share. Probably."),
        FunItem("burger", "🍔", "burgers", 0.25, "Extra cheese on yours."),
        FunItem("ice_cream", "🍦", "tubs of ice cream", 0.5, "One spoon each?"),
        FunItem("teddy", "🧸", "teddy bears", 0.5, "That's a lot of cuddles."),
        FunItem("peach", "🍑", "peaches", 0.15, "And the best one is you."),
        FunItem(
            "romcom", "🍿", "rom-coms", 110.0, "And they all end with a kiss.", FunMeasure.CARDIO_MINUTES
        ),
        FunItem(
            "song", "🎧", "songs", 3.5, "You were the main character in every one.", FunMeasure.CARDIO_MINUTES
        ),
        FunItem(
            "sitcom", "📺", "sitcom episodes", 22.0, "No skipping the intro.", FunMeasure.CARDIO_MINUTES
        ),
        FunItem(
            "face_mask", "🧖‍♀️", "face masks", 15.0, "That glow is real, though.", FunMeasure.CARDIO_MINUTES
        ),
        FunItem(
            "flight", "🗼", "flights to Paris", 570.0, "Pack a dress.", FunMeasure.CARDIO_MINUTES
        )
    )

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
