package com.sculptflow.app.presentation.onboarding

import java.time.LocalDate
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.di.AppContainer
import com.sculptflow.domain.model.BodyMetabolicTargets
import com.sculptflow.domain.model.ProfileSetupAnswers
import com.sculptflow.domain.model.ProfileSetupStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileSetupUiState(
    val step: ProfileSetupStep = ProfileSetupStep.BODY,
    val answers: ProfileSetupAnswers = ProfileSetupAnswers(),
    /** The step moved forward (true) or back (false), for the slide direction. */
    val forward: Boolean = true,
    /** Set once the answers are saved (or skipped); the welcome flow moves on to the tour. */
    val finished: Boolean = false
)

/**
 * Holds the setup while it is on screen, so a rotation or the system's dark-mode switch never
 * loses an answer. Nothing is written until [finish] (the last step, or "Skip setup"), so Back
 * can change any answer freely.
 *
 * In a preview (adb intent on a phone that already has her data) [finish] saves nothing.
 */
class ProfileSetupViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(freshState())
    val state: StateFlow<ProfileSetupUiState> = _state.asStateFlow()

    private fun freshState() = ProfileSetupUiState(
        answers = ProfileSetupSaver.startingAnswers(
            prefs = container.preferencesStore.state.value,
            cycleOn = container.cycleRepository.currentSettings().enabled
        )
    )

    /** Back to the first page with what the phone has now (each preview starts clean). */
    fun startOver() {
        _state.value = freshState()
    }

    private val saver by lazy { container.profileSetupSaver }

    fun update(change: (ProfileSetupAnswers) -> ProfileSetupAnswers) {
        _state.update { it.copy(answers = change(it.answers)) }
    }

    /**
     * Next on a step: keeps what is on screen. The height ruler, age and weight dial always show a
     * number, so Next without touching them means "yes, that's me" and keeps the number shown.
     */
    fun next() {
        val current = _state.value
        val nextStep = ProfileSetupStep.next(current.step) ?: return
        _state.update {
            it.copy(
                step = nextStep,
                forward = true,
                answers = acceptShownDefaults(current.step, it.answers)
            )
        }
    }

    /** "Not now" on a step: forgets that step's answer, then moves on. */
    fun skipStep() {
        update { answers -> clearStep(_state.value.step, answers) }
        next()
    }

    /** Back inside setup. Returns false on the first step, so the caller goes to the welcome page. */
    fun back(): Boolean {
        val previous = ProfileSetupStep.previous(_state.value.step) ?: return false
        _state.update { it.copy(step = previous, forward = false) }
        return true
    }

    /** Back from the tour lands on the last setup step again, not on a new setup. */
    fun reopenAtEnd() {
        _state.update { it.copy(step = ProfileSetupStep.READY, forward = false, finished = false) }
    }

    fun finish(preview: Boolean) {
        // Units are always an answer (every picker shows them), so even a fully skipped setup saves those.
        if (!preview) {
            val answers = _state.value.answers
            container.appScope.launch { runCatching { saver.save(answers) } }
        }
        _state.update { it.copy(finished = true) }
    }

    /** Daily calories, protein and water from her answers, the same numbers Progress shows. */
    fun targetsFor(answers: ProfileSetupAnswers): BodyMetabolicTargets? {
        val prefs = container.preferencesStore.state.value
        return container.observeBodyMetrics.computeMetabolicTargets(
            weightKg = answers.weightKg,
            heightCm = answers.heightCm,
            ageYears = answers.ageYears,
            activityLevel = answers.activityLevel ?: prefs.activityLevel,
            goalFocus = answers.goalFocus ?: prefs.goalFocus
        )
    }

    private fun acceptShownDefaults(step: ProfileSetupStep, answers: ProfileSetupAnswers): ProfileSetupAnswers = when (step) {
        ProfileSetupStep.BODY -> answers.copy(
            heightCm = (answers.heightCm ?: ProfileSetupAnswers.DEFAULT_HEIGHT_CM)
                .coerceIn(ProfileSetupAnswers.MIN_HEIGHT_CM, ProfileSetupAnswers.MAX_HEIGHT_CM)
        )
        ProfileSetupStep.BIRTHDAY -> {
            // The birthday wheel always shows a date; Next means "that's my birthday".
            val today = LocalDate.now()
            val birth = answers.birthDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: ProfileSetupAnswers.defaultBirthDate(today)
            answers.copy(birthDateIso = birth.toString(), ageYears = ProfileSetupAnswers.ageOn(birth, today))
        }
        ProfileSetupStep.WEIGHT -> answers.copy(weightKg = answers.weightKg ?: ProfileSetupAnswers.DEFAULT_WEIGHT_KG)
        else -> answers
    }

    private fun clearStep(step: ProfileSetupStep, answers: ProfileSetupAnswers): ProfileSetupAnswers = when (step) {
        ProfileSetupStep.BODY -> answers.copy(heightCm = null)
        ProfileSetupStep.BIRTHDAY -> answers.copy(ageYears = null, birthDateIso = null)
        ProfileSetupStep.WEIGHT -> answers.copy(weightKg = null, targetWeightKg = null)
        ProfileSetupStep.MEASUREMENTS -> answers.copy(measurementsCm = emptyMap())
        ProfileSetupStep.GOAL -> answers.copy(goalFocus = null)
        ProfileSetupStep.WEEK -> answers.copy(activityLevel = null, reminder = null)
        ProfileSetupStep.CYCLE -> answers.copy(cycleAware = null, lastPeriodStartIso = null)
        ProfileSetupStep.READY -> answers
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProfileSetupViewModel(container) as T
    }
}
