package com.tapelog.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.data.ProfileStore
import com.tapelog.app.data.WorkoutRepository
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class WorkoutExerciseUiItem(
    val item: WorkoutExerciseEntity,
    val exercise: ExerciseEntity,
    val sets: List<WorkoutSetEntity>,
    val previousSets: List<WorkoutSetEntity>,
)

data class WorkoutUiState(
    val exercises: List<ExerciseEntity> = emptyList(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val activeSession: WorkoutSessionEntity? = null,
    val sessionItems: List<WorkoutExerciseUiItem> = emptyList(),
    val preferredUnit: WeightUnit = WeightUnit.KG,
    val error: String? = null,
)

class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val profileStore: ProfileStore,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkoutUiState())
    val state: StateFlow<WorkoutUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.exercises, repository.sessions, profileStore.profile) { exercises, sessions, profile ->
                Triple(exercises, sessions, profile.preferredUnit)
            }.collect { (exercises, sessions, unit) ->
                _state.value = _state.value.copy(exercises = exercises, sessions = sessions, preferredUnit = unit)
            }
        }
        refreshActiveSession()
    }

    fun startSession() = launchAction {
        repository.startSession(profileStore.profile.first().preferredUnit.name)
        refresh()
    }

    fun createExercise(name: String, muscle: String?, notes: String = "") = launchAction {
        repository.createExercise(name, muscle, notes)
        refresh()
    }

    fun changeUnit() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.setSessionUnit(session.id, if (session.unit == "KG") "LB" else "KG")
        refresh()
    }

    fun addExercise(exerciseId: Long) = launchAction {
        val session = _state.value.activeSession ?: error("Inicia un entrenamiento primero.")
        repository.addExercise(session.id, exerciseId)
        refresh()
    }

    fun saveExerciseNote(item: WorkoutExerciseEntity, note: String) = launchAction {
        repository.saveExerciseNote(item, note)
        refresh()
    }

    fun addSet(workoutExerciseId: Long) = launchAction {
        repository.addSet(workoutExerciseId)
        refresh()
    }

    fun saveSet(set: WorkoutSetEntity, displayWeight: Double?, unit: String) = launchAction {
        repository.saveSet(set, displayWeight, unit)
        refresh()
    }

    fun completeSet(set: WorkoutSetEntity, displayWeight: Double?, unit: String) = launchAction {
        repository.saveSet(set, displayWeight, unit)
        repository.completeSet(set.id)
        refresh()
    }

    fun finishSession() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.finishSession(session.id)
        refresh()
    }

    fun archiveExercise(exercise: ExerciseEntity) = launchAction {
        repository.archiveExercise(exercise)
        refresh()
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun refreshActiveSession() = launchAction { refresh() }

    private suspend fun refresh() {
        val session = repository.activeSession()
        val items = session?.let { active ->
            repository.sessionExercises(active.id).map { detail ->
                WorkoutExerciseUiItem(
                    item = detail.workoutExercise,
                    exercise = detail.exercise,
                    sets = detail.sets,
                    previousSets = repository.previousSets(detail.exercise.id),
                )
            }
        }.orEmpty()
        _state.value = _state.value.copy(activeSession = session, sessionItems = items)
    }

    private fun launchAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { action() }
                .onFailure { _state.value = _state.value.copy(error = it.message ?: "No se pudo guardar el cambio.") }
        }
    }
}

class WorkoutViewModelFactory(
    private val repository: WorkoutRepository,
    private val profileStore: ProfileStore,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutViewModel::class.java))
        return WorkoutViewModel(repository, profileStore) as T
    }
}
