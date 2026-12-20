package com.tapelog.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapelog.app.data.ProfileStore
import com.tapelog.app.data.WorkoutRepository
import com.tapelog.app.data.WorkoutRoutineRepository
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.RoutineFolderEntity
import com.tapelog.app.data.local.WorkoutRoutineEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.domain.MuscleVolumeEntry
import com.tapelog.app.domain.MuscleVolumeWeighting
import com.tapelog.app.domain.RoutineDurationEstimator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class RoutineExerciseUi(
    val template: WorkoutRoutineExerciseEntity,
    val exercise: ExerciseEntity?,
)

data class RoutineUi(
    val routine: WorkoutRoutineEntity,
    val exercises: List<RoutineExerciseUi>,
    val estimatedDurationSeconds: Int = 0,
    val muscleVolume: List<MuscleVolumeEntry> = emptyList(),
) {
    val totalSets: Int get() = exercises.sumOf { it.template.targetSets }
}

data class RoutinesUiState(
    val routines: List<RoutineUi> = emptyList(),
    val folders: List<RoutineFolderEntity> = emptyList(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val activeSession: WorkoutSessionEntity? = null,
    val primaryMuscleWeight: Double = MuscleVolumeWeighting.DEFAULT_PRIMARY_WEIGHT,
    val secondaryMuscleWeight: Double = MuscleVolumeWeighting.DEFAULT_SECONDARY_WEIGHT,
    val includeIndirectMuscleVolume: Boolean = true,
    val error: String? = null,
    val startingRoutineId: Long? = null,
    val loaded: Boolean = false,
)

private data class RoutineStateSnapshot(
    val routines: List<RoutineUi>,
    val folders: List<RoutineFolderEntity>,
    val exercises: List<ExerciseEntity>,
    val active: WorkoutSessionEntity?,
    val primaryWeight: Double,
    val secondaryWeight: Double,
    val includeIndirect: Boolean,
)

/** Fuente compartida para la cuadrícula de Inicio y el detalle de una rutina. */
class RoutinesViewModel(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: WorkoutRoutineRepository,
    private val profileStore: ProfileStore,
) : ViewModel() {

    private val _state = MutableStateFlow(RoutinesUiState())
    val state: StateFlow<RoutinesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                routineRepository.routines,
                workoutRepository.exercises,
                workoutRepository.sessions,
                routineRepository.folders,
                profileStore.profile,
            ) { routines, exercises, sessions, folders, profile ->
                val exerciseById = exercises.associateBy { it.id }
                RoutineStateSnapshot(
                    routines = routines.map { routine ->
                        val items = routine.exercises
                            .sortedBy { it.orderIndex }
                            .map { template ->
                                RoutineExerciseUi(template, exerciseById[template.exerciseId])
                            }
                        RoutineUi(
                            routine = routine.routine,
                            exercises = items,
                            estimatedDurationSeconds = RoutineDurationEstimator.estimateSeconds(routine.exercises),
                            muscleVolume = MuscleVolumeWeighting.routineVolume(
                                templates = routine.exercises,
                                musclesByExercise = items.mapNotNull { entry ->
                                    entry.exercise?.let { exercise ->
                                        entry.template.exerciseId to (exercise.muscleGroup to exercise.secondaryMuscleGroups)
                                    }
                                }.toMap(),
                                primaryWeight = profile.primaryMuscleSetWeight,
                                secondaryWeight = profile.secondaryMuscleSetWeight,
                                includeIndirect = profile.includeIndirectMuscleVolume,
                            ),
                        )
                    },
                    folders = folders,
                    exercises = exercises,
                    active = sessions.firstOrNull { it.status == WorkoutSessionEntity.STATUS_ACTIVE },
                    primaryWeight = profile.primaryMuscleSetWeight,
                    secondaryWeight = profile.secondaryMuscleSetWeight,
                    includeIndirect = profile.includeIndirectMuscleVolume,
                )
            }.collect { snapshot ->
                _state.value = _state.value.copy(
                    routines = snapshot.routines,
                    folders = snapshot.folders,
                    exercises = snapshot.exercises,
                    activeSession = snapshot.active,
                    primaryMuscleWeight = snapshot.primaryWeight,
                    secondaryMuscleWeight = snapshot.secondaryWeight,
                    includeIndirectMuscleVolume = snapshot.includeIndirect,
                    loaded = true,
                )
            }
        }
    }

    fun startRoutine(routineId: Long, onStarted: () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(error = null, startingRoutineId = routineId)
            runCatching {
                routineRepository.startRoutine(routineId, profileStore.profile.first().preferredUnit.name)
            }.onSuccess {
                _state.value = _state.value.copy(startingRoutineId = null)
                onStarted()
            }.onFailure {
                _state.value = _state.value.copy(
                    startingRoutineId = null,
                    error = it.message ?: "No se pudo iniciar la rutina.",
                )
            }
        }
    }

    fun continueActiveWorkout(onContinue: () -> Unit) {
        if (_state.value.activeSession != null) onContinue()
    }

    fun moveRoutineToFolder(routineId: Long, folderId: Long?) {
        viewModelScope.launch {
            runCatching { routineRepository.setRoutineFolder(routineId, folderId) }
                .onFailure {
                    _state.value = _state.value.copy(error = it.message ?: "No se pudo mover la rutina.")
                }
        }
    }

    fun setIncludeIndirectMuscleVolume(enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                profileStore.update { it.copy(includeIndirectMuscleVolume = enabled) }
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No se pudo guardar la preferencia.")
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}

class RoutinesViewModelFactory(
    private val workoutRepository: WorkoutRepository,
    private val routineRepository: WorkoutRoutineRepository,
    private val profileStore: ProfileStore,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(RoutinesViewModel::class.java))
        return RoutinesViewModel(workoutRepository, routineRepository, profileStore) as T
    }
}
