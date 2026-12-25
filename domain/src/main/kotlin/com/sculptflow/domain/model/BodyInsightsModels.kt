package com.sculptflow.domain.model

import kotlin.math.roundToInt

enum class WeightUnit(val suffix: String, val label: String) {
    KG("kg", "kg"),
    LBS("lbs", "lbs");

    fun fromKg(kg: Double): Double = when (this) {
        KG -> kg
        LBS -> kg * KG_TO_LBS
    }

    fun toKg(value: Double): Double = when (this) {
        KG -> value
        LBS -> value / KG_TO_LBS
    }

    fun formatValue(kg: Double): String {
        val converted = (fromKg(kg) * 10.0).roundToInt() / 10.0
        return if (converted % 1.0 == 0.0) converted.toInt().toString() else "%.1f".format(java.util.Locale.US, converted)
    }

    companion object {
        const val KG_TO_LBS = 2.20462262
    }
}

enum class LengthUnit(val suffix: String, val label: String) {
    CM("cm", "cm"),
    IN("in", "in");

    fun fromCm(cm: Double): Double = when (this) {
        CM -> cm
        IN -> cm / INCH_TO_CM
    }

    fun toCm(value: Double): Double = when (this) {
        CM -> value
        IN -> value * INCH_TO_CM
    }

    fun formatValue(cm: Double): String {
        val converted = (fromCm(cm) * 10.0).roundToInt() / 10.0
        return if (converted % 1.0 == 0.0) converted.toInt().toString() else "%.1f".format(java.util.Locale.US, converted)
    }

    companion object {
        const val INCH_TO_CM = 2.54

        fun cmToFeetInches(cm: Double): Pair<Int, Int> {
            val totalInches = (cm / INCH_TO_CM).roundToInt().coerceAtLeast(0)
            val feet = totalInches / 12
            val inches = totalInches % 12
            return feet to inches
        }

        fun feetInchesToCm(feet: Int, inches: Int): Double {
            val totalInches = (feet * 12 + inches).coerceAtLeast(0)
            return ((totalInches * INCH_TO_CM) * 10.0).roundToInt() / 10.0
        }
    }
}

enum class BodyTimeframe(val label: String, val daysBack: Long?) {
    SEVEN_DAYS("7D", 7L),
    ONE_MONTH("1M", 30L),
    THREE_MONTHS("3M", 90L),
    SIX_MONTHS("6M", 180L),
    ALL("All", null),
    CUSTOM("Custom", null)
}

enum class BodyEvaluationTone {
    WATCHFUL,
    OPTIMAL,
    ELEVATED,
    HIGH
}

data class BodyRangeBand(
    val label: String,
    val minInclusive: Double,
    val maxExclusive: Double,
    val tone: BodyEvaluationTone
)

data class BodyHealthMetricEvaluation(
    val id: String,
    val title: String,
    val valueFormatted: String,
    val unitLabel: String,
    val statusLabel: String,
    val tone: BodyEvaluationTone,
    val evaluationSummary: String,
    val suggestionCopy: String,
    val minScale: Double,
    val maxScale: Double,
    val markerValue: Double,
    val bands: List<BodyRangeBand>,
    /** Earlier values of the same number, oldest first, for a small trend line. Empty when there is none. */
    val trendPoints: List<BodyMetricPoint> = emptyList(),
    /** How it moved since the first value in [trendPoints], for example "−1.2% since 12 Nov". */
    val changeLabel: String? = null
)

data class BodyMetricRangeStats(
    val type: BodyMetricType,
    val filteredPoints: List<BodyMetricPoint>,
    val movingAverage7DPoints: List<BodyMetricPoint> = emptyList(),
    val minValue: Double?,
    val latestValue: Double?,
    val maxValue: Double?,
    val periodDelta: Double?,
    val periodDeltaPercent: Double?,
    val periodAverage: Double?,
    val goalValue: Double?,
    val startDateIso: String?,
    val endDateIso: String?
)

enum class ActivityLevel(val label: String, val multiplier: Double, val hydrationBonusMl: Int) {
    SEDENTARY("Desk / light steps", 1.2, 0),
    LIGHT("1-2 workouts a week", 1.375, 250),
    MODERATE("3-5 workouts a week", 1.55, 450),
    ACTIVE("6+ sessions a week", 1.725, 650)
}

enum class BodyGoalFocus(val label: String, val calorieOffset: Int) {
    MAINTAIN("Maintain and recomp", 0),
    LEAN_TONE("Lean and tone", -280),
    GLUTE_STRENGTH("Build glutes and strength", 220)
}

data class BodyMetabolicTargets(
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val targetKcal: Int,
    val proteinMinG: Int,
    val proteinMaxG: Int,
    val hydrationTargetMl: Int,
    val goalLabel: String
)

data class BodyMetricDateDiff(
    val label: String,
    val unitSuffix: String,
    val isWeight: Boolean,
    val fromValue: Double?,
    val toValue: Double?,
    val deltaValue: Double?,
    /** Set when that check-in didn't include this measurement, so her last one before it is shown. */
    val fromMeasuredOnIso: String? = null,
    val toMeasuredOnIso: String? = null
)

data class BodyDateComparison(
    val baselineDateIso: String,
    val targetDateIso: String,
    val rows: List<BodyMetricDateDiff>
)

data class BodyMeasurementGuideInfo(
    val type: BodyMetricType,
    val howToMeasure: String,
    val consistencyTip: String
)

object BodyMeasurementGuides {
    private val byType: Map<BodyMetricType, BodyMeasurementGuideInfo> = mapOf(
        BodyMetricType.WEIGHT to BodyMeasurementGuideInfo(
            type = BodyMetricType.WEIGHT,
            howToMeasure = "Step on the scale barefoot on a hard flat surface wearing light clothes or minimal attire.",
            consistencyTip = "Weigh in right after waking up and using the washroom, before food or water, then look at 7-day trends rather than day-to-day swings."
        ),
        BodyMetricType.WAIST to BodyMeasurementGuideInfo(
            type = BodyMetricType.WAIST,
            howToMeasure = "Wrap a soft tape level around your natural narrowest torso point (usually just above the navel) after a normal relaxed exhale.",
            consistencyTip = "Avoid sucking in your stomach or pulling the tape tight into the skin; check once a week under similar morning conditions."
        ),
        BodyMetricType.HIP_GLUTES to BodyMeasurementGuideInfo(
            type = BodyMetricType.HIP_GLUTES,
            howToMeasure = "Stand with feet together and wrap the tape parallel to the floor around the fullest projection of your glutes and hips.",
            consistencyTip = "Use a mirror from the side to keep the tape horizontal all the way around so glute progression stays accurate."
        ),
        BodyMetricType.THIGH to BodyMeasurementGuideInfo(
            type = BodyMetricType.THIGH,
            howToMeasure = "Measure the mid-thigh (about halfway between hip crease and top of kneecap) while standing evenly on both feet.",
            consistencyTip = "Measure the same side every time (usually dominant leg) with relaxed quads."
        ),
        BodyMetricType.ARM to BodyMeasurementGuideInfo(
            type = BodyMetricType.ARM,
            howToMeasure = "Measure around the midpoint between shoulder acromion and elbow with your arm relaxed down or consistently flexed.",
            consistencyTip = "Pick either relaxed or flexed and stick to the exact same posture on check-in days."
        ),
        BodyMetricType.NECK to BodyMeasurementGuideInfo(
            type = BodyMetricType.NECK,
            howToMeasure = "Measure right below the larynx (Adam's apple) with tape sloped slightly downward toward the front while standing relaxed.",
            consistencyTip = "Optional metric used together with Waist and Hips for the body fat estimate."
        )
    )

    fun forType(type: BodyMetricType): BodyMeasurementGuideInfo =
        byType.getValue(type)
}

/** The same evaluation with every length shown in her unit; it is always calculated in cm. */
fun BodyHealthMetricEvaluation.inUnit(unit: LengthUnit): BodyHealthMetricEvaluation {
    if (unit == LengthUnit.CM) return this
    val cm = valueFormatted.toDoubleOrNull()?.takeIf { unitLabel == LengthUnit.CM.suffix }
    return copy(
        valueFormatted = if (cm == null) valueFormatted else (if (cm >= 0) "+" else "") + unit.formatValue(cm),
        unitLabel = if (cm == null) unitLabel else unit.suffix,
        evaluationSummary = Regex("(\\d+(?:\\.\\d+)?) cm").replace(evaluationSummary) { match ->
            "${unit.formatValue(match.groupValues[1].toDouble())} ${unit.suffix}"
        }
    )
}

/**
 * Body fat % estimated from a tape measure (US Navy formula for women, Hodgdon and Beckett), the
 * same estimate as the Body composition card. Needs height, waist, hips and neck in cm; null when
 * any is missing or the numbers can't be right.
 */
fun navyBodyFatPercent(heightCm: Double?, waistCm: Double?, hipCm: Double?, neckCm: Double?): Double? {
    if (heightCm == null || heightCm < 100.0 || waistCm == null || hipCm == null || neckCm == null) return null
    val girth = waistCm + hipCm - neckCm
    if (girth <= 20.0) return null
    val raw = 163.205 * kotlin.math.log10(girth / 2.54) -
        97.684 * kotlin.math.log10(heightCm / 2.54) -
        78.387
    return (raw.coerceIn(8.0, 55.0) * 10.0).roundToInt() / 10.0
}

/**
 * Her body fat estimate on each check-in day, oldest first. A measurement she skipped on a day is
 * taken from her last check-in that had it (neck rarely changes), so a day with only a new waist
 * still counts. Days before all three were ever measured are left out.
 */
fun bodyFatHistory(entries: List<BodyMetricEntry>, heightCm: Double?): List<BodyMetricPoint> {
    if (heightCm == null) return emptyList()
    var waist: Double? = null
    var hip: Double? = null
    var neck: Double? = null
    val byDay = linkedMapOf<String, Double>()
    entries.sortedWith(compareBy<BodyMetricEntry>({ it.dateIso }, { it.loggedAtEpochMs })).forEach { entry ->
        val touched = entry.waistCm != null || entry.hipGlutesCm != null || entry.neckCm != null
        entry.waistCm?.let { waist = it }
        entry.hipGlutesCm?.let { hip = it }
        entry.neckCm?.let { neck = it }
        if (touched) navyBodyFatPercent(heightCm, waist, hip, neck)?.let { byDay[entry.dateIso] = it }
    }
    return byDay.map { (day, value) -> BodyMetricPoint(day, value) }
}
