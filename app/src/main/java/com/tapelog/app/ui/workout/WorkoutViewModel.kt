package com.tapelog.app.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.data.ProfileStore
import com.tapelog.app.data.WorkoutRepository
import com.tapelog.app.data.WorkoutRoutineRepository
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.RoutineFolderEntity
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.WorkoutReordering
import com.tapelog.app.domain.WorkoutSummary
import com.tapelog.app.domain.model.ExerciseCategory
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
    val completedVolumeKg: Double get() = sets.filter { it.isCompleted && !it.isWarmup && !it.isTimed }
        .sumOf { set -> (set.weightKg ?: 0.0) * (set.repetitions ?: 0) + set.drops.sumOf { it.volumeKg } }
    val completedTimedSeconds: Int get() = sets
        .filter { it.isCompleted && !it.isWarmup && it.isTimed }
        .sumOf { it.durationSeconds ?: 0 }
    val previousBestKg: Double? get() = previousSets
        .filter { it.isCompleted && !it.isWarmup && !it.isTimed }
        .maxOfOrNull { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) }
    val currentBestKg: Double? get() = sets
        .filter { it.isCompleted && !it.isWarmup && !it.isTimed }
        .maxOfOrNull { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) }
    val failureSets: Int get() = sets.count { it.isCompleted && it.isFailure && !it.isWarmup }
    val dropSets: Int get() = sets.count { it.isCompleted && it.isDropSet && !it.isWarmup }
    val isPersonalRecord: Boolean
        get() {
            val previous = previousBestKg ?: return false
            val current = currentBestKg ?: return false
            return previous > 0.0 && current > previous
        }
}

sealed interface WorkoutUndo {
    data class DeletedSet(val set: WorkoutSetEntity) : WorkoutUndo
    data class DeletedExercise(val snapshot: WorkoutRepository.DeletedExerciseSnapshot, val name: String) : WorkoutUndo
}

data class WorkoutUiState(
    val exercises: List<ExerciseEntity> = emptyList(),
    val sessions: List<WorkoutSessionEntity> = emptyList(),
    val analyticsRows: List<WorkoutAnalyticsSetRow> = emptyList(),
    val routines: List<WorkoutRoutineWithExercises> = emptyList(),
    val folders: List<RoutineFolderEntity> = emptyList(),
    val activeSession: WorkoutSessionEntity? = null,
    val sessionItems: List<WorkoutExerciseUiItem> = emptyList(),
    val collapsedExerciseIds: Set<Long> = emptySet(),
    val preferredUnit: WeightUnit = WeightUnit.KG,
    val defaultBarWeightKg: Double = 20.0,
    val availablePlatesKg: List<Double> = emptyList(),
    val primaryMuscleWeight: Double = 1.0,
    val secondaryMuscleWeight: Double = 0.5,
    val includeIndirectMuscleVolume: Boolean = true,
    val error: String? = null,
    val lastSummary: WorkoutSummary? = null,
    val pendingUndo: WorkoutUndo? = null,
    val undoMessage: String? = null,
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
                exercises to (sessions to profile)
            }.collect { (exercises, sessionProfile) ->
                val (sessions, profile) = sessionProfile
                _state.value = _state.value.copy(
                    exercises = exercises,
                    sessions = sessions,
                    preferredUnit = profile.preferredUnit,
                    defaultBarWeightKg = profile.defaultBarWeightKg,
                    availablePlatesKg = profile.platesKgCsv.split(",")
                        .mapNotNull { it.trim().replace(',', '.').toDoubleOrNull() }
                        .filter { it > 0.0 },
                    primaryMuscleWeight = profile.primaryMuscleSetWeight,
                    secondaryMuscleWeight = profile.secondaryMuscleSetWeight,
                    includeIndirectMuscleVolume = profile.includeIndirectMuscleVolume,
                )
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
        viewModelScope.launch {
            routineRepository.folders.collect { folders ->
                _state.value = _state.value.copy(folders = folders)
            }
        }
        refreshActiveSession()
    }

    // Rutinas
    fun createRoutine(name: String, folderId: Long? = null) = launchAction {
        routineRepository.createRoutine(name, folderId = folderId)
    }

    fun duplicateRoutine(id: Long) = launchAction { routineRepository.duplicateRoutine(id) }

    fun toggleRoutineSuperset(routineId: Long, itemId: Long) = launchAction {
        routineRepository.toggleSuperset(routineId, itemId)
    }

    /** Reordena los ejercicios de una rutina (drag & drop) con los ids en su nuevo orden. */
    fun reorderRoutineExercises(routineId: Long, orderedIds: List<Long>) = launchAction {
        routineRepository.reorder(routineId, orderedIds)
    }

    fun deleteRoutine(id: Long) = launchAction { routineRepository.deleteRoutine(id) }

    fun renameRoutine(id: Long, name: String, notes: String) = launchAction {
        routineRepository.renameRoutine(id, name, notes)
    }

    /** Guarda la configuración (series, reps, peso, descanso, modo) de un ejercicio de rutina. */
    fun updateRoutineExercise(
        item: WorkoutRoutineExerciseEntity,
        sets: Int,
        reps: String,
        displayWeight: Double?,
        unit: String,
        restSeconds: Int,
        targetType: String = WorkoutSetEntity.TYPE_REPS,
        targetDurationSeconds: Int? = null,
    ) = launchAction {
        val weightKg = displayWeight?.let { if (unit == "LB") it / 2.2046226218 else it }
        routineRepository.updateRoutineExercise(
            item,
            sets = sets,
            reps = reps,
            weightKg = weightKg,
            restSeconds = restSeconds,
            targetType = targetType,
            targetDurationSeconds = targetDurationSeconds,
        )
    }

    // Carpetas de rutinas
    fun createFolder(name: String) = launchAction { routineRepository.createFolder(name) }

    fun renameFolder(id: Long, name: String) = launchAction { routineRepository.renameFolder(id, name) }

    fun deleteFolder(id: Long) = launchAction { routineRepository.deleteFolder(id) }

    fun moveRoutineToFolder(routineId: Long, folderId: Long?) = launchAction {
        routineRepository.setRoutineFolder(routineId, folderId)
    }

    fun setIncludeIndirectMuscleVolume(enabled: Boolean) = launchAction {
        profileStore.update { it.copy(includeIndirectMuscleVolume = enabled) }
    }

    fun removeExerciseFromRoutine(item: WorkoutRoutineExerciseEntity) = launchAction {
        routineRepository.removeExercise(item)
    }

    fun addExerciseToRoutine(
        routineId: Long, exerciseId: Long, sets: Int, reps: String,
        displayWeight: Double?, unit: String, restSeconds: Int,
        targetType: String = "REPS", targetDurationSeconds: Int? = null,
    ) = launchAction {
        val weightKg = displayWeight?.let { if (unit == "LB") it / 2.2046226218 else it }
        routineRepository.addExercise(
            routineId, exerciseId, sets, reps, weightKg, restSeconds,
            targetType = targetType,
            targetDurationSeconds = targetDurationSeconds,
        )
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
        secondaryMuscles: List<MuscleGroup> = emptyList(),
        notes: String = "",
        preferredUnit: String = _state.value.preferredUnit.name,
        category: ExerciseCategory = ExerciseCategory.DEFAULT,
        description: String = "",
    ) = launchAction {
        repository.createExercise(name, muscle, secondaryMuscles, notes, preferredUnit, category, description)
        refresh()
    }

    fun updateExercise(
        exercise: ExerciseEntity,
        name: String,
        muscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup>,
        preferredUnit: String,
        category: ExerciseCategory,
        description: String = exercise.description,
    ) = launchAction {
        repository.updateExercise(exercise, name, muscle, secondaryMuscles, preferredUnit, category, description)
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
        val name = _state.value.sessionItems.firstOrNull { it.item.id == item.id }?.exercise?.name ?: "Ejercicio"
        val snapshot = repository.deleteExercise(item)
        _state.value = _state.value.copy(
            collapsedExerciseIds = _state.value.collapsedExerciseIds - item.id,
            pendingUndo = WorkoutUndo.DeletedExercise(snapshot, name),
            undoMessage = "Ejercicio eliminado",
        )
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

    fun toggleFailure(set: WorkoutSetEntity) = launchAction {
        repository.setFailure(set.id, !set.isFailure)
        refresh()
    }

    fun addDrop(set: WorkoutSetEntity, displayWeight: Double, unit: String, repetitions: Int) = launchAction {
        repository.addDrop(set.id, displayWeight, unit, repetitions)
        refresh()
    }

    fun updateDrop(set: WorkoutSetEntity, index: Int, displayWeight: Double?, unit: String, repetitions: Int?) = launchAction {
        repository.updateDrop(set.id, index, displayWeight, unit, repetitions)
        refresh()
    }

    fun setDropCompleted(set: WorkoutSetEntity, index: Int, completed: Boolean, displayWeight: Double?, unit: String, repetitions: Int?) = launchAction {
        repository.setDropCompleted(set.id, index, completed, displayWeight, unit, repetitions)
        refresh()
    }

    fun removeDrop(set: WorkoutSetEntity, index: Int) = launchAction {
        repository.removeDrop(set.id, index)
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
        val deleted = repository.deleteSet(set.id)
        _state.value = _state.value.copy(
            pendingUndo = WorkoutUndo.DeletedSet(deleted),
            undoMessage = "Serie eliminada",
        )
        refresh()
    }

    fun deleteLastSet(workoutExerciseId: Long) = launchAction {
        val deleted = repository.deleteLastSet(workoutExerciseId)
        _state.value = _state.value.copy(
            pendingUndo = WorkoutUndo.DeletedSet(deleted),
            undoMessage = "Serie eliminada",
        )
        refresh()
    }

    fun undoLastDelete() = launchAction {
        when (val undo = _state.value.pendingUndo) {
            is WorkoutUndo.DeletedSet -> repository.restoreDeletedSet(undo.set)
            is WorkoutUndo.DeletedExercise -> repository.restoreDeletedExercise(undo.snapshot)
            null -> return@launchAction
        }
        _state.value = _state.value.copy(pendingUndo = null, undoMessage = null)
        refresh()
    }

    fun clearUndo() {
        _state.value = _state.value.copy(pendingUndo = null, undoMessage = null)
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

    /** Recarga la sesión activa al volver a la pestaña de entrenamientos. */
    fun refreshActiveSession() = launchAction { refresh() }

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
