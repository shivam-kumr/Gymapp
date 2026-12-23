package com.sculptflow.app.data.repository

import android.content.Context
import com.sculptflow.app.data.catalog.ExerciseSwapCatalog
import com.sculptflow.app.data.catalog.RoutineCatalogSeed
import com.sculptflow.app.data.catalog.StretchAndTermsSeed
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.TrainingTerm
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.usecase.SwapMatcher
import com.sculptflow.domain.usecase.SwapQuality
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class FittrCatalogEntryDto(
    val id: String,
    val name: String,
    val category: String = "",
    val dayType: String = "PULL",
    val muscleGroup: String = "FULL_BODY",
    val setsAndReps: String = "3 × 12",
    val methodology: String = "STRAIGHT",
    val restPeriodLabel: String = "1–2 mins",
    val defaultRestSeconds: Int = 90,
    val guidance: String = "",
    val formCues: List<String> = emptyList(),
    val assetFolder: String = "",
    val thumbnailUrl: String = "",
    val youtubeUrl: String = "",
    val defaultSets: Int = 3,
    val defaultReps: Int = 12,
    val defaultDurationMinutes: Int = 0
)

class ExerciseRepositoryImpl(
    private val context: Context? = null
) : ExerciseRepository {

    private val allExercises: List<Exercise> = RoutineCatalogSeed.mainExercises
    private val extraSwaps: List<Exercise> = ExerciseSwapCatalog.extraSwapExercises
    private val allStretches: List<Exercise> = StretchAndTermsSeed.stretches
    private val fittrExercises: List<Exercise> by lazy { loadFittrCatalog() }
    private val combinedMap: Map<String, Exercise> by lazy {
        (allExercises + extraSwaps + allStretches + fittrExercises).associateBy { it.id }
    }

    private val unifiedLegsPeachIds: Set<String> = setOf(
        "legs_bodyweight_squats",
        "legs_leg_press",
        "legs_leg_extensions",
        "peach_a_tempo_leg_curl",
        "peach_a_deficit_rdl",
        "peach_a_barbell_glute_bridge",
        "peach_a_hyper_ss_abductors",
        "legs_abductors_adductors",
        "peach_a_split_stance_rdl",
        "peach_b_prone_leg_curl",
        "peach_b_paused_stiff_dl",
        "peach_b_vsquat_good_mornings",
        "peach_b_standing_single_curl",
        "peach_b_reverse_lunges",
        "legs_calf_raises"
    )

    override fun getAllExercises(): List<Exercise> = allExercises

    // Built once (the FITTR catalog is ~780 KB of JSON). SculptFlowApp pre-warms these on a
    // background thread at launch so the first screen never parses JSON on the main thread.
    private val cachedCatalogExercises: List<Exercise> by lazy {
        (allExercises + extraSwaps + allStretches + fittrExercises).distinctBy { it.id }
    }
    // Movement and station are read from every name once: Train asks for swaps on every state change.
    private val swapCandidates: List<SwapMatcher.Candidate> by lazy {
        (allExercises + extraSwaps + fittrExercises)
            .filter { !it.isPrePostStretch && !SwapQuality.isMobilityDrill(it) }
            .distinctBy { it.id }
            .map { SwapMatcher.Candidate(it) }
    }
    private val swapsById = ConcurrentHashMap<String, List<Exercise>>()

    /** Forces the lazy catalog caches to load; call from a background thread. */
    fun prewarm() {
        cachedCatalogExercises.size
        combinedMap.size
        swapCandidates.size
    }

    override fun getCatalogExercises(): List<Exercise> = cachedCatalogExercises

    override fun getExercisesForDay(dayType: WorkoutDayType): List<Exercise> = when (dayType) {
        WorkoutDayType.STRETCH -> allStretches.sortedBy { it.orderIndex }
        WorkoutDayType.LEGS,
        WorkoutDayType.PEACH_A,
        WorkoutDayType.PEACH_B -> allExercises
            .filter { it.id in unifiedLegsPeachIds }
            .distinctBy { it.id }
        else -> allExercises
            .filter { it.dayType == dayType }
            .sortedBy { it.orderIndex }
    }

    override fun getMandatoryStretchesForDay(dayType: WorkoutDayType): List<Exercise> {
        val targetGroups = when (dayType) {
            WorkoutDayType.STRETCH -> setOf(
                MuscleGroup.STRETCH_SCAPULA,
                MuscleGroup.STRETCH_BACK,
                MuscleGroup.STRETCH_HIP
            )
            WorkoutDayType.PULL,
            WorkoutDayType.PUSH -> setOf(MuscleGroup.STRETCH_SCAPULA, MuscleGroup.STRETCH_BACK)
            WorkoutDayType.LEGS,
            WorkoutDayType.PEACH_A,
            WorkoutDayType.PEACH_B -> setOf(MuscleGroup.STRETCH_HIP, MuscleGroup.STRETCH_BACK)
            WorkoutDayType.REST_CARDIO -> setOf(
                MuscleGroup.STRETCH_SCAPULA,
                MuscleGroup.STRETCH_BACK,
                MuscleGroup.STRETCH_HIP
            )
        }
        return allStretches
            .filter { it.muscleGroup in targetGroups }
            .sortedBy { it.orderIndex }
    }

    override fun getAllStretches(): List<Exercise> = allStretches.sortedBy { it.orderIndex }

    override fun getExerciseById(id: String): Exercise? = combinedMap[id]

    override fun getSwapAlternatives(exerciseId: String): List<Exercise> {
        val base = combinedMap[exerciseId] ?: return emptyList()
        return swapsById.getOrPut(exerciseId) {
            val curated = ExerciseSwapCatalog.swapIdsByExerciseId[exerciseId].orEmpty()
                .mapNotNull { combinedMap[it] }
                .filter { it.id != exerciseId }
            (curated + SwapMatcher.rankFor(base, swapCandidates)).distinctBy { it.id }
        }
    }

    override fun getTrainingTerms(): List<TrainingTerm> = StretchAndTermsSeed.trainingTerms

    private fun loadFittrCatalog(): List<Exercise> {
        val rawJson = readCatalogJson() ?: return emptyList()
        val json = Json { ignoreUnknownKeys = true }
        val dtos = runCatching {
            json.decodeFromString<List<FittrCatalogEntryDto>>(rawJson)
        }.getOrDefault(emptyList())

        return dtos.mapIndexed { idx, dto ->
            val day = runCatching { WorkoutDayType.valueOf(dto.dayType) }
                .getOrDefault(WorkoutDayType.PULL)
            val muscle = runCatching { MuscleGroup.valueOf(dto.muscleGroup) }
                .getOrDefault(MuscleGroup.FULL_BODY)
            val method = runCatching { SetMethodology.valueOf(dto.methodology) }
                .getOrDefault(SetMethodology.STRAIGHT)
            Exercise(
                id = dto.id,
                name = dto.name,
                dayType = day,
                muscleGroup = muscle,
                setsAndReps = dto.setsAndReps,
                isMustPerform = false,
                methodology = method,
                restPeriodLabel = dto.restPeriodLabel,
                defaultRestSeconds = dto.defaultRestSeconds,
                guidance = dto.guidance,
                formCues = dto.formCues,
                assetFolder = dto.assetFolder,
                youtubeUrl = dto.youtubeUrl,
                youtubeAuthor = "FITTR",
                isPrePostStretch = false,
                defaultSets = dto.defaultSets,
                defaultReps = dto.defaultReps,
                defaultDurationMinutes = dto.defaultDurationMinutes,
                orderIndex = 1_000 + idx,
                prGroupId = dto.id,
                thumbnailUrl = dto.thumbnailUrl,
                categoryLabel = dto.category.takeIf { it.isNotBlank() },
                isCatalogExtra = true
            )
        }
    }

    private fun readCatalogJson(): String? {
        val ctx = context
        if (ctx != null) {
            runCatching {
                ctx.assets.open(FITTR_ASSET_FILE).bufferedReader().use { return it.readText() }
            }
        }
        val jvmPaths = listOf(
            File("src/main/assets/$FITTR_ASSET_FILE"),
            File("app/src/main/assets/$FITTR_ASSET_FILE")
        )
        return jvmPaths.firstOrNull { it.exists() }?.readText()
    }

    private companion object {
        const val FITTR_ASSET_FILE = "fittr_exercise_catalog.json"
    }
}
