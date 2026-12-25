package com.sculptflow.app.presentation.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.di.AppContainer
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.TrainingTerm
import com.sculptflow.domain.model.WorkoutDayType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import com.sculptflow.app.data.local.PreferencesStore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("All"),
    PULL("Pull & Back"),
    PUSH("Push & Chest"),
    LEGS_PEACH("Legs & Glutes"),
    ABS_CORE("Abs & Core"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    CARDIO("Cardio & HIIT"),
    REHAB("Rehab"),
    YOGA("Yoga"),
    STRETCH("Stretches")
}

@Immutable
data class LibraryUiState(
    val selectedFilter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val targetRoutineDay: WorkoutDayType? = null,
    val totalCatalogCount: Int = 0,
    val exercises: List<Exercise> = emptyList(),
    val addedByDay: Map<WorkoutDayType, Set<String>> = emptyMap(),
    val defaultAddedIds: Set<String> = emptySet(),
    val personalBests: List<PersonalBest> = emptyList(),
    val trainingTerms: List<TrainingTerm> = emptyList(),
    val activeGuideExercise: Exercise? = null,
    val pendingAddExercise: Exercise? = null
) {
    val activeTargetDay: WorkoutDayType?
        get() = targetRoutineDay
}

sealed interface LibraryEvent {
    data class SelectFilter(val filter: LibraryFilter) : LibraryEvent
    data class SearchQueryChanged(val query: String) : LibraryEvent
    data class SetTargetRoutineDay(val dayType: WorkoutDayType?) : LibraryEvent
    data class OpenGuide(val exercise: Exercise) : LibraryEvent
    data object CloseGuide : LibraryEvent
    data class RequestAddExercise(val exercise: Exercise) : LibraryEvent
    data object DismissRoutinePicker : LibraryEvent
    data class AddExerciseToDay(val dayType: WorkoutDayType, val exercise: Exercise) : LibraryEvent
    data class RemoveExerciseFromDay(val dayType: WorkoutDayType, val exercise: Exercise) : LibraryEvent
}

class LibraryViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val filterFlow = MutableStateFlow(LibraryFilter.ALL)
    private val searchFlow = MutableStateFlow("")
    private val targetDayFlow = MutableStateFlow<WorkoutDayType?>(null)
    private val guideExerciseFlow = MutableStateFlow<Exercise?>(null)
    private val pendingPickerFlow = MutableStateFlow<Exercise?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val fullCatalog: List<Exercise> by lazy {
        container.exerciseRepository.getCatalogExercises()
    }

    private data class QueryParams(
        val filter: LibraryFilter,
        val search: String,
        val targetDay: WorkoutDayType?,
        val guide: Exercise?,
        val picker: Exercise?
    )

    private val queryFlow = combine(
        filterFlow,
        searchFlow,
        targetDayFlow,
        guideExerciseFlow,
        pendingPickerFlow
    ) { filter, search, targetDay, guide, picker ->
        QueryParams(filter, search, targetDay, guide, picker)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        queryFlow,
        container.observePersonalBests(),
        container.observeRoutineAdditions(),
        container.preferencesStore.state.map { it.removedRoutineExercises }.distinctUntilChanged()
    ) { params, pbs, additions, removed ->
        val trimmedQuery = params.search.trim().lowercase()
        val filtered = fullCatalog.filter { ex ->
            val matchesFilter = when (params.filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.PULL -> ex.dayType == WorkoutDayType.PULL || ex.muscleGroup == MuscleGroup.BACK
                LibraryFilter.PUSH -> ex.dayType == WorkoutDayType.PUSH || ex.muscleGroup == MuscleGroup.CHEST
                LibraryFilter.LEGS_PEACH -> ex.muscleGroup in setOf(
                    MuscleGroup.QUADS,
                    MuscleGroup.HAMSTRINGS,
                    MuscleGroup.GLUTES,
                    MuscleGroup.CALVES
                )
                LibraryFilter.ABS_CORE -> ex.muscleGroup == MuscleGroup.ABS_CORE ||
                    ex.muscleGroup == MuscleGroup.FULL_BODY
                LibraryFilter.SHOULDERS -> ex.muscleGroup == MuscleGroup.SHOULDERS
                LibraryFilter.ARMS -> ex.muscleGroup in setOf(
                    MuscleGroup.BICEPS,
                    MuscleGroup.TRICEPS,
                    MuscleGroup.FOREARMS
                )
                LibraryFilter.CARDIO -> ex.muscleGroup == MuscleGroup.CARDIO ||
                    ex.dayType == WorkoutDayType.REST_CARDIO
                LibraryFilter.REHAB -> ex.muscleGroup == MuscleGroup.REHAB_MOBILITY
                LibraryFilter.YOGA -> ex.muscleGroup == MuscleGroup.YOGA
                LibraryFilter.STRETCH -> ex.isPrePostStretch || ex.muscleGroup in setOf(
                    MuscleGroup.STRETCH_SCAPULA,
                    MuscleGroup.STRETCH_BACK,
                    MuscleGroup.STRETCH_HIP
                )
            }
            val matchesQuery = trimmedQuery.isBlank() ||
                ex.name.lowercase().contains(trimmedQuery) ||
                (ex.categoryLabel?.lowercase()?.contains(trimmedQuery) == true) ||
                ex.muscleGroup.label.lowercase().contains(trimmedQuery)
            matchesFilter && matchesQuery
        }

        val addedMap = additions
            .groupBy { it.dayType }
            .mapValues { (_, list) -> list.map { it.exerciseId }.toSet() }

        val targetDay = params.targetDay
        val defaultIdsForTarget = if (targetDay != null) {
            // One she took out of the routine can be added back from here.
            container.exerciseRepository.getExercisesForDay(targetDay).map { it.id }
                .filterTo(HashSet()) { PreferencesStore.routineKey(targetDay, it) !in removed }
        } else {
            emptySet()
        }

        LibraryUiState(
            selectedFilter = params.filter,
            searchQuery = params.search,
            targetRoutineDay = params.targetDay,
            totalCatalogCount = fullCatalog.size,
            exercises = filtered,
            addedByDay = addedMap,
            defaultAddedIds = defaultIdsForTarget,
            personalBests = pbs,
            trainingTerms = container.exerciseRepository.getTrainingTerms(),
            activeGuideExercise = params.guide,
            pendingAddExercise = params.picker
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        // This view model is created at app start. Reading the catalog for the initial value would
        // parse ~780 KB of JSON on the main thread before the first frame, so the list is built in
        // the background and is ready by the time she opens the library.
        started = SharingStarted.Eagerly,
        initialValue = LibraryUiState()
    )

    fun onEvent(event: LibraryEvent) {
        when (event) {
            is LibraryEvent.SelectFilter -> filterFlow.value = event.filter
            is LibraryEvent.SearchQueryChanged -> searchFlow.value = event.query
            is LibraryEvent.SetTargetRoutineDay -> {
                targetDayFlow.value = event.dayType
                filterFlow.value = when (event.dayType) {
                    WorkoutDayType.PULL -> LibraryFilter.PULL
                    WorkoutDayType.PUSH -> LibraryFilter.PUSH
                    WorkoutDayType.LEGS,
                    WorkoutDayType.PEACH_A,
                    WorkoutDayType.PEACH_B -> LibraryFilter.LEGS_PEACH
                    WorkoutDayType.REST_CARDIO -> LibraryFilter.CARDIO
                    WorkoutDayType.STRETCH -> LibraryFilter.STRETCH
                    null -> LibraryFilter.ALL
                }
            }
            is LibraryEvent.OpenGuide -> guideExerciseFlow.value = event.exercise
            is LibraryEvent.CloseGuide -> guideExerciseFlow.value = null
            is LibraryEvent.RequestAddExercise -> {
                val targetDay = targetDayFlow.value
                if (targetDay != null) {
                    val alreadyAdded = uiState.value.addedByDay[targetDay]?.contains(event.exercise.id) == true
                    if (alreadyAdded) {
                        onEvent(LibraryEvent.RemoveExerciseFromDay(targetDay, event.exercise))
                    } else {
                        onEvent(LibraryEvent.AddExerciseToDay(targetDay, event.exercise))
                    }
                } else {
                    pendingPickerFlow.value = event.exercise
                }
            }
            is LibraryEvent.DismissRoutinePicker -> pendingPickerFlow.value = null
            is LibraryEvent.AddExerciseToDay -> {
                container.preferencesStore.restoreRoutineExercise(event.dayType, event.exercise.id)
                viewModelScope.launch {
                    container.addExerciseToRoutine(event.dayType, event.exercise.id)
                    com.sculptflow.app.platform.enqueueExerciseImagePrefetch(container.appContext)
                    pendingPickerFlow.value = null
                    _messages.emit("Added ${event.exercise.name} to ${event.dayType.label}")
                }
            }
            is LibraryEvent.RemoveExerciseFromDay -> {
                viewModelScope.launch {
                    container.removeExerciseFromRoutine(event.dayType, event.exercise.id)
                    com.sculptflow.app.platform.enqueueExerciseImagePrefetch(container.appContext)
                    _messages.emit("Removed ${event.exercise.name} from ${event.dayType.label}")
                }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(container) as T
    }
}
