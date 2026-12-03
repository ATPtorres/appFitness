package com.tapelog.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.data.ProfileStore
import com.tapelog.app.data.WorkoutRepository
import com.tapelog.app.data.WorkoutRoutineRepository
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.WorkoutReordering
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
) {
    val unit: WeightUnit get() = item.weightUnit
    val completedSets: Int get() = sets.count { it.isCompleted && !it.isWarmup }
    val completedVolumeKg: Double get() = sets.filter { it.isCompleted && !it.isWarmup }
        .sumOf { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) }
    val previousBestKg: Double? get() = previousSets
        .filter { it.isCompleted && !it.isWarmup }
        .maxOfOrNull { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) }
    val currentBestKg: Double? get() = sets
        .filter { it.isCompleted && !it.isWarmup }
        .maxOfOrNull { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) }
    val isPersonalRecord: Boolean
        get() {
            val previous = previousBestKg ?: return false
            val current = currentBestKg ?: return false
            return previous > 0.0 && current > previous
        }
}

data class WorkoutUiState(
    val exercises: List<ExerciseEntity> = emptyList(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val analyticsRows: List<WorkoutAnalyticsSetRow> = emptyList(),
    val routines: List<WorkoutRoutineWithExercises> = emptyList(),
    val activeSession: WorkoutSessionEntity? = null,
    val sessionItems: List<WorkoutExerciseUiItem> = emptyList(),
    val collapsedExerciseIds: Set<Long> = emptySet(),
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

    // Rutinas
    fun createRoutine(name: String) = launchAction { routineRepository.createRoutine(name) }

    fun duplicateRoutine(id: Long) = launchAction { routineRepository.duplicateRoutine(id) }

    fun toggleRoutineSuperset(routineId: Long, itemId: Long) = launchAction {
        routineRepository.toggleSuperset(routineId, itemId)
    }

    fun deleteRoutine(id: Long) = launchAction { routineRepository.deleteRoutine(id) }

    fun removeExerciseFromRoutine(item: WorkoutRoutineExerciseEntity) = launchAction {
        routineRepository.removeExercise(item)
    }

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

    // Sesión
    fun startSession() = launchAction {
        repository.startSession(profileStore.profile.first().preferredUnit.name)
        refresh()
    }

    fun createExercise(
        name: String,
        muscle: MuscleGroup,
        notes: String = "",
        preferredUnit: String = _state.value.preferredUnit.name,
    ) = launchAction {
        repository.createExercise(name, muscle, notes, preferredUnit)
        refresh()
    }

    fun changeUnit() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.setSessionUnit(session.id, if (session.unit == "KG") "LB" else "KG")
        refresh()
    }

    fun setExerciseUnit(item: WorkoutExerciseEntity, unit: String) = launchAction {
        repository.setExerciseUnit(item, unit)
        refresh()
    }

    fun addExercise(exerciseId: Long) = launchAction {
        val session = _state.value.activeSession ?: error("Inicia un entrenamiento primero.")
        val id = repository.addExercise(session.id, exerciseId)
        _state.value = _state.value.copy(collapsedExerciseIds = _state.value.collapsedExerciseIds - id)
        refresh()
    }

    fun deleteExercise(item: WorkoutExerciseEntity) = launchAction {
        repository.deleteExercise(item)
        _state.value = _state.value.copy(collapsedExerciseIds = _state.value.collapsedExerciseIds - item.id)
        refresh()
    }

    fun replaceExercise(item: WorkoutExerciseEntity, newExerciseId: Long) = launchAction {
        repository.replaceExercise(item, newExerciseId)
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

    /** Reordenamiento drag & drop: actualiza la UI al instante y persiste el nuevo orden. */
    fun moveExerciseTo(itemId: Long, targetIndex: Int) = launchAction {
        val items = _state.value.sessionItems
        val from = items.indexOfFirst { it.item.id == itemId }
        if (from < 0 || targetIndex !in items.indices || from == targetIndex) return@launchAction
        val orderedIds = WorkoutReordering.move(items.map { it.item.id }, from, targetIndex)
        val byId = items.associateBy { it.item.id }
        _state.value = _state.value.copy(sessionItems = orderedIds.mapNotNull { byId[it] })
        val sessionId = _state.value.activeSession?.id ?: return@launchAction
        repository.reorderExercises(sessionId, orderedIds)
    }

    fun toggleExerciseCollapsed(id: Long) {
        val collapsed = _state.value.collapsedExerciseIds
        _state.value = _state.value.copy(
            collapsedExerciseIds = if (id in collapsed) collapsed - id else collapsed + id,
        )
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

    // Series
    fun addSet(workoutExerciseId: Long) = launchAction {
        repository.addSet(workoutExerciseId)
        refresh()
    }

    fun toggleSetType(set: WorkoutSetEntity) = launchAction {
        repository.saveSet(
            set.copy(setType = if (set.setType == WorkoutSetEntity.TYPE_WARMUP) WorkoutSetEntity.TYPE_EFFECTIVE else WorkoutSetEntity.TYPE_WARMUP),
            set.weightKg,
            "KG",
        )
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

    fun uncompleteSet(set: WorkoutSetEntity, displayWeight: Double?, unit: String) = launchAction {
        repository.saveSet(set, displayWeight, unit)
        repository.uncompleteSet(set.id)
        refresh()
    }

    fun deleteSet(set: WorkoutSetEntity) = launchAction {
        repository.deleteSet(set.id)
        refresh()
    }

    fun deleteLastSet(workoutExerciseId: Long) = launchAction {
        repository.deleteLastSet(workoutExerciseId)
        refresh()
    }

    // Temporizador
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

    // Cierre
    fun finishSession() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.finishSession(session.id)
        val summary = repository.summaryForSession(session.id)
        _state.value = _state.value.copy(lastSummary = summary)
        refresh()
    }

    fun discardSession() = launchAction {
        val session = _state.value.activeSession ?: return@launchAction
        repository.discardSession(session.id)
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
                    sets = detail.sets.sortedBy { it.setNumber },
                    previousSets = repository.previousSets(detail.exercise.id),
                )
            }
        }.orEmpty()
        val previousSessionId = _state.value.activeSession?.id
        val collapsed = if (session != null && session.id != previousSessionId) {
            // Al abrir una sesión, muestra el primer ejercicio y pliega el resto.
            items.drop(1).map { it.item.id }.toSet()
        } else {
            _state.value.collapsedExerciseIds.intersect(items.map { it.item.id }.toSet())
        }
        _state.value = _state.value.copy(
            activeSession = session,
            sessionItems = items,
            collapsedExerciseIds = collapsed,
        )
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
