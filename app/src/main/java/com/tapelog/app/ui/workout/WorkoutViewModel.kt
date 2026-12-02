package com.tapelog.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.data.ProfileStore
import com.tapelog.app.data.WorkoutRepository
import com.tapelog.app.data.WorkoutRoutineRepository
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.WorkoutSummary
import com.tapelog.app.domain.model.MuscleGroup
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
    val analyticsRows: List<WorkoutAnalyticsSetRow> = emptyList(),
    val routines: List<WorkoutRoutineWithExercises> = emptyList(),
    val activeSession: WorkoutSessionEntity? = null,
    val sessionItems: List<WorkoutExerciseUiItem> = emptyList(),
    val preferredUnit: WeightUnit = WeightUnit.KG,
    val error: String? = null,
    val lastSummary: WorkoutSummary? = null,
)

class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val profileStore: ProfileStore,
    private val routineRepository: WorkoutRoutineRepository,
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
        viewModelScope.launch {
            repository.analyticsRows.collect { rows ->
                _state.value = _state.value.copy(analyticsRows = rows)
            }
        }
        viewModelScope.launch {
            routineRepository.routines.collect { routines ->
                _state.value = _state.value.copy(routines = routines)
            }
        }
        refreshActiveSession()
    }

    fun createRoutine(name: String) = launchAction { routineRepository.createRoutine(name) }

    fun duplicateRoutine(id: Long) = launchAction { routineRepository.duplicateRoutine(id) }

    fun toggleRoutineSuperset(routineId: Long, itemId: Long) = launchAction {
        routineRepository.toggleSuperset(routineId, itemId)
    }

    fun deleteRoutine(id: Long) = launchAction { routineRepository.deleteRoutine(id) }

    fun addExerciseToRoutine(
        routineId: Long, exerciseId: Long, sets: Int, reps: String,
        displayWeight: Double?, unit: String, restSeconds: Int,
    ) = launchAction {
        val weightKg = displayWeight?.let { if (unit == "LB") it / 2.2046226218 else it }
        routineRepository.addExercise(routineId, exerciseId, sets, reps, weightKg, restSeconds)
    }

    fun startRoutine(routineId: Long) = launchAction {
        routineRepository.startRoutine(routineId, profileStore.profile.first().preferredUnit.name)
        refresh()
    }

    fun toggleSuperset(item: WorkoutExerciseEntity) = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        val items = _state.value.sessionItems
        val index = items.indexOfFirst { it.item.id == item.id }
        if (index < 0 || index + 1 >= items.size) error("Añade otro ejercicio debajo para formar una superserie.")
        val next = items[index + 1].item
        val group = item.supersetGroupId ?: next.supersetGroupId ?: "SS-${session.id}-${item.id}"
        val remove = item.supersetGroupId != null && item.supersetGroupId == next.supersetGroupId
        repository.setSupersetGroup(item, if (remove) null else group)
        repository.setSupersetGroup(next, if (remove) null else group)
        refresh()
    }

    fun startSession() = launchAction {
        repository.startSession(profileStore.profile.first().preferredUnit.name)
        refresh()
    }

    fun createExercise(name: String, muscle: MuscleGroup, notes: String = "") = launchAction {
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

    fun saveExerciseGroup(item: WorkoutExerciseEntity, group: String) = launchAction {
        repository.setExerciseGroup(item, group)
        refresh()
    }

    fun moveExercise(item: WorkoutExerciseEntity, direction: Int) = launchAction {
        val ordered = _state.value.sessionItems.map { it.item }.toMutableList()
        val index = ordered.indexOfFirst { it.id == item.id }
        val target = index + direction
        if (index < 0 || target !in ordered.indices) return@launchAction
        val moved = ordered.removeAt(index)
        ordered.add(target, moved)
        repository.reorderExercises(item.sessionId, ordered.map { it.id })
        refresh()
    }

    fun duplicateSession(sessionId: Long) = launchAction {
        repository.duplicateSession(sessionId, profileStore.profile.first().preferredUnit.name)
        refresh()
    }

    fun saveExerciseNote(item: WorkoutExerciseEntity, note: String) = launchAction {
        repository.saveExerciseNote(item, note)
        refresh()
    }

    fun setExerciseRest(item: WorkoutExerciseEntity, seconds: Int) = launchAction {
        repository.setExerciseRest(item, seconds)
        refresh()
    }

    fun pauseSession() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.pauseSession(session.id)
        refresh()
    }

    fun resumeSession() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.resumeSession(session.id)
        refresh()
    }

    fun pauseRest() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.pauseRest(session.id)
        refresh()
    }

    fun resumeRest() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.resumeRest(session.id)
        refresh()
    }

    fun adjustRest(seconds: Int) = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.adjustRest(session.id, seconds)
        refresh()
    }

    fun skipRest() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.skipRest(session.id)
        refresh()
    }

    fun addSet(workoutExerciseId: Long) = launchAction {
        repository.addSet(workoutExerciseId)
        refresh()
    }

    fun toggleSetType(set: WorkoutSetEntity) = launchAction {
        repository.saveSet(set.copy(setType = if (set.setType == WorkoutSetEntity.TYPE_WARMUP) WorkoutSetEntity.TYPE_EFFECTIVE else WorkoutSetEntity.TYPE_WARMUP), set.weightKg, "KG")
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
        val summary = repository.summaryForSession(session.id)
        _state.value = _state.value.copy(lastSummary = summary)
        refresh()
    }

    fun dismissSummary() { _state.value = _state.value.copy(lastSummary = null) }

    fun archiveExercise(exercise: ExerciseEntity) = launchAction {
        repository.archiveExercise(exercise)
        refresh()
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun refreshActiveSession() = launchAction { refresh() }

    private suspend fun refresh() {
        var session = repository.activeSession()
        if (session?.restEndAt != null && session.restEndAt <= System.currentTimeMillis()) {
            session = repository.clearExpiredRest(session.id)
        }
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
    private val routineRepository: WorkoutRoutineRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutViewModel::class.java))
        return WorkoutViewModel(repository, profileStore, routineRepository) as T
    }
}

