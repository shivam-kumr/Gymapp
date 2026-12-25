package com.sculptflow.domain.model

import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * The short "about you" setup a new phone shows after the welcome page, before the tour.
 *
 * It asks only for things the app already uses and already stores (height, age, today's weight
 * and tape measurements, goal, target weight, how often she trains, a gym reminder, and the
 * opt-in cycle-aware training). Nothing here is a new kind of data: the app layer writes each
 * answer to the same place More › Your profile, Body check-in, Reminders and Cycle-aware
 * training already use, so all of it can be changed later from More and is in backups the same
 * way it always was.
 */
enum class ProfileSetupStep(val shortLabel: String) {
    /** Height, on its own page. */
    BODY("You"),
    /** Her birthday, on its own page after height. */
    BIRTHDAY("Birthday"),
    WEIGHT("Weight"),
    MEASUREMENTS("Measurements"),
    GOAL("Goal"),
    WEEK("Your week"),
    CYCLE("Cycle"),
    READY("Ready");

    companion object {
        val ordered: List<ProfileSetupStep> = entries.toList()

        /** The step after [step], or null when [step] is the last one (setup is finished). */
        fun next(step: ProfileSetupStep): ProfileSetupStep? = ordered.getOrNull(step.ordinal + 1)

        /** The step before [step], or null on the first one (Back goes to the welcome page). */
        fun previous(step: ProfileSetupStep): ProfileSetupStep? = ordered.getOrNull(step.ordinal - 1)

        /** How far along the bar is: 1 of 8 on the first step, 8 of 8 on Ready. */
        fun progress(step: ProfileSetupStep): Float = (step.ordinal + 1).toFloat() / ordered.size
    }
}

/** Every tape measurement the app tracks, in the order the check-in shows them. */
val SetupMeasurementTypes: List<BodyMetricType> = BodyMetricType.entries.filter { it != BodyMetricType.WEIGHT }

/** A gym reminder chosen in setup. Hours stay inside what Reminders allows (5 to 22). */
data class SetupReminder(
    val enabled: Boolean,
    val hour: Int = 19,
    val minute: Int = 0
)

/**
 * What she answered. Null means "not answered" (skipped, or never reached), and a null answer
 * never changes what the phone already has. Lengths are always kept in cm and weights in kg;
 * [weightUnit] and [lengthUnit] only decide how they are shown.
 */
data class ProfileSetupAnswers(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val heightCm: Double? = null,
    val ageYears: Int? = null,
    /** Her birthday from the wheel; when set, [ageYears] is worked out from it (and grows each year). */
    val birthDateIso: String? = null,
    val weightKg: Double? = null,
    val measurementsCm: Map<BodyMetricType, Double> = emptyMap(),
    val goalFocus: BodyGoalFocus? = null,
    val targetWeightKg: Double? = null,
    val activityLevel: ActivityLevel? = null,
    val reminder: SetupReminder? = null,
    val cycleAware: Boolean? = null,
    val lastPeriodStartIso: String? = null
) {
    /**
     * The same answers with anything out of range dropped (never stretched to the nearest edge,
     * so a slip of the finger can't save a wrong number). Uses the same limits as the rest of the
     * app: height 120 to 220 cm (the ruler), age 15 to 85, weight and each measurement inside its
     * [BodyMetricType] range, reminders 5:00 to 22:59, and a period start in the last 90 days.
     */
    fun sanitized(today: LocalDate): ProfileSetupAnswers {
        val cleanMeasurements = measurementsCm
            .filterKeys { it != BodyMetricType.WEIGHT }
            .mapValues { (_, value) -> roundTenth(value) }
            .filter { (type, value) -> value in type.minValue..type.maxValue }
        val periodStart = lastPeriodStartIso
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { !it.isAfter(today) && !it.isBefore(today.minusDays(MAX_PERIOD_LOOKBACK_DAYS)) }
        val birth = birthDateIso
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { ageOn(it, today) in MIN_AGE..MAX_AGE }
        return copy(
            heightCm = heightCm?.let(::roundTenth)?.takeIf { it in MIN_HEIGHT_CM..MAX_HEIGHT_CM },
            ageYears = birth?.let { ageOn(it, today) } ?: ageYears?.takeIf { it in MIN_AGE..MAX_AGE },
            birthDateIso = birth?.toString(),
            weightKg = weightKg?.let(::roundTenth)?.takeIf { it in WEIGHT_RANGE },
            measurementsCm = cleanMeasurements,
            targetWeightKg = targetWeightKg?.let(::roundTenth)?.takeIf { it in WEIGHT_RANGE },
            reminder = reminder?.takeIf { it.hour in 5..22 && it.minute in 0..59 },
            // A period date only means something when cycle-aware training is on.
            lastPeriodStartIso = periodStart?.takeIf { cycleAware == true }?.toString()
        )
    }

    /**
     * Today's body check-in from her weight and measurements, the same row Body check-in saves,
     * or null when she gave neither.
     */
    fun toCheckIn(id: String, dateIso: String, loggedAtEpochMs: Long): BodyMetricEntry? {
        if (weightKg == null && measurementsCm.isEmpty()) return null
        return BodyMetricEntry(
            id = id,
            dateIso = dateIso,
            weightKg = weightKg,
            waistCm = measurementsCm[BodyMetricType.WAIST],
            hipGlutesCm = measurementsCm[BodyMetricType.HIP_GLUTES],
            thighCm = measurementsCm[BodyMetricType.THIGH],
            armCm = measurementsCm[BodyMetricType.ARM],
            neckCm = measurementsCm[BodyMetricType.NECK],
            notes = CHECK_IN_NOTE,
            loggedAtEpochMs = loggedAtEpochMs
        )
    }

    /** True when at least one question has an answer worth saving. */
    val hasAnything: Boolean
        get() = heightCm != null || ageYears != null || weightKg != null || measurementsCm.isNotEmpty() ||
            goalFocus != null || targetWeightKg != null || activityLevel != null || reminder != null ||
            cycleAware != null

    /** Her body fat % from height, waist, hips and neck, when she gave all four. */
    fun bodyFatEstimate(): Double? = navyBodyFatPercent(
        heightCm,
        measurementsCm[BodyMetricType.WAIST],
        measurementsCm[BodyMetricType.HIP_GLUTES],
        measurementsCm[BodyMetricType.NECK]
    )

    /**
     * The short lines on the Ready page, in her units ("Height" to "163 cm"). Only what she
     * answered is listed.
     */
    fun summaryLines(): List<Pair<String, String>> = buildList {
        heightCm?.let { add("Height" to formatHeight(it, lengthUnit)) }
        birthDateIso?.let { iso ->
            runCatching { LocalDate.parse(iso) }.getOrNull()?.let { birth ->
                add("Birthday" to "${birth.dayOfMonth} ${MONTHS_SHORT[birth.monthValue - 1]} ${birth.year}")
            }
        }
        ageYears?.let { add("Age" to "$it") }
        weightKg?.let { add("Weight" to "${weightUnit.formatValue(it)} ${weightUnit.suffix}") }
        if (measurementsCm.isNotEmpty()) {
            val count = measurementsCm.size
            add("Measurements" to if (count == 1) "1 saved" else "$count saved")
        }
        bodyFatEstimate()?.let { add("Body fat (tape estimate)" to "%.1f%%".format(java.util.Locale.ENGLISH, it)) }
        goalFocus?.let { add("Goal" to it.label) }
        targetWeightKg?.let { add("Target weight" to "${weightUnit.formatValue(it)} ${weightUnit.suffix}") }
        activityLevel?.let { add("Training" to it.label) }
        reminder?.let { add("Gym reminder" to if (it.enabled) formatClock(it.hour, it.minute) else "Off") }
        cycleAware?.let { add("Cycle-aware training" to if (it) "On" else "Off") }
    }

    companion object {
        const val MIN_HEIGHT_CM = 120.0
        const val MAX_HEIGHT_CM = 220.0
        const val MIN_AGE = 15
        const val MAX_AGE = 85
        const val MAX_PERIOD_LOOKBACK_DAYS = 90L
        const val CHECK_IN_NOTE = "Starting point"

        /** Where the pickers start when the phone has nothing yet. */
        const val DEFAULT_HEIGHT_CM = 163.0
        const val DEFAULT_AGE = 24

        val MONTHS_SHORT = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        /** Whole years from [birth] to [today]. */
        fun ageOn(birth: LocalDate, today: LocalDate): Int = java.time.Period.between(birth, today).years

        /**
         * Where the birthday wheel starts: her birthday (the one the birthday treat already knows)
         * in the year that makes her [DEFAULT_AGE] today.
         */
        fun defaultBirthDate(today: LocalDate): LocalDate {
            val guess = BoyfriendPerksCatalog.herBirthday.atYear(today.year - DEFAULT_AGE)
            return if (ageOn(guess, today) < DEFAULT_AGE) guess.minusYears(1) else guess
        }

        /** The oldest and youngest birthdays the wheel offers (ages 85 to 15). */
        fun birthYearRange(today: LocalDate): IntRange = (today.year - MAX_AGE - 1)..(today.year - MIN_AGE)
        val DEFAULT_WEIGHT_KG: Double = BodyMetricType.WEIGHT.defaultSeedValue

        private val WEIGHT_RANGE = BodyMetricType.WEIGHT.minValue..BodyMetricType.WEIGHT.maxValue

        private fun roundTenth(value: Double): Double = (value * 10.0).roundToInt() / 10.0

        fun formatHeight(cm: Double, unit: LengthUnit): String = when (unit) {
            LengthUnit.CM -> "${cm.roundToInt()} cm"
            LengthUnit.IN -> {
                val (feet, inches) = LengthUnit.cmToFeetInches(cm)
                "$feet'$inches\""
            }
        }

        /** 19:00 → "7:00 PM", the way the Reminders row in More shows it. */
        fun formatClock(hour: Int, minute: Int): String {
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val suffix = if (hour < 12) "AM" else "PM"
            return "$h12:${minute.toString().padStart(2, '0')} $suffix"
        }
    }
}
