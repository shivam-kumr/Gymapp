package com.sculptflow.domain.model

/**
 * How an exercise is loaded, so the Plates helper only shows where plates go on: a bar, an EZ bar,
 * a Smith machine or a plate-loaded machine. Dumbbells, kettlebells, cables, bands, bodyweight and
 * pin-stack machines get no Plates button.
 */
enum class PlateLoading(
    /** The bar the helper starts from. A plate-loaded machine counts only the plates. */
    val defaultBarKg: Double,
    val note: String?
) {
    BARBELL(20.0, null),
    EZ_BAR(10.0, "EZ bars are usually about 10 kg. Pick another weight if yours is different."),
    SMITH(15.0, "Smith bars weigh different amounts. Check the sticker on the machine and pick the closest."),
    PLATE_MACHINE(0.0, "Only the plates you load count here, not the machine itself."),
    NONE(0.0, null);

    val usesPlates: Boolean get() = this != NONE

    companion object {
        /**
         * Reads the exercise's name first; only when the name says nothing about the equipment does
         * it look at the picture folder's name (for example "Reverse Lunges" in Dumbbell_Lunges).
         */
        fun of(name: String, assetFolder: String = ""): PlateLoading =
            classify(name) ?: classify(assetFolder) ?: NONE

        /** [shownOverride] is her own switch in the guide: true or false wins over the guess. */
        fun resolve(name: String, assetFolder: String, shownOverride: Boolean?): PlateLoading {
            val guess = of(name, assetFolder)
            return when (shownOverride) {
                null -> guess
                false -> NONE
                true -> if (guess == NONE) BARBELL else guess
            }
        }

        private val noPlates = listOf(
            "dumbbell", "kettlebell", "cable", "band", "tube", "resistance", "bodyweight", "body weight",
            "bottle", "backpack", "ball", "inverted", "medicine", "pulldown", "pull-up", "pull up", "chin-up"
        )
        private val plateMachine = listOf(
            "leg press", "hack squat", "v-squat", "v squat", "vsquat", "pendulum", "belt squat",
            "hip thrust machine", "glute drive", "plate loaded", "plate-loaded", "lever", "landmine", "sled"
        )
        private val barbellWords = listOf(
            "barbell", "bench press", "deadlift", "rdl", "romanian", "good morning", "good-morning",
            "hip thrust", "rack pull", "military press", "overhead press", "bent over row", "bent-over row",
            "pendlay", "back squat", "front squat", "pause squat", "zercher", "floor press", "skull crusher"
        )

        private fun classify(raw: String): PlateLoading? {
            if (raw.isBlank()) return null
            val text = " " + raw.lowercase().replace('_', ' ') + " "
            if (noPlates.any { it in text } || Regex("\\bdb\\b").containsMatchIn(text)) return NONE
            if ("smith" in text) return SMITH
            if ("ez bar" in text || "ez-bar" in text || "ezbar" in text || "z bar" in text || "ez curl" in text) return EZ_BAR
            if ("barbell" in text) return BARBELL
            if (plateMachine.any { it in text } || Regex("\\bt[- ]?bar\\b").containsMatchIn(text)) return PLATE_MACHINE
            if ("machine" in text) return NONE
            if (barbellWords.any { it in text }) return BARBELL
            return null
        }
    }
}
