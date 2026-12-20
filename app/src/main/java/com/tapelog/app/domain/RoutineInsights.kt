package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import com.tapelog.app.domain.model.MuscleGroup
import java.util.Locale

/**
 * Estimación rápida de la duración de una rutina:
 * - 1 minuto de ejecución por serie (o la duración objetivo si la serie es por tiempo);
 * - todos los descansos configurados entre series (el último descanso de cada ejercicio no se suma).
 */
object RoutineDurationEstimator {
    const val EXECUTION_SECONDS_PER_SET = 60

    fun estimateSeconds(templates: List<WorkoutRoutineExerciseEntity>): Int =
        templates.sumOf { template ->
            val sets = template.targetSets.coerceAtLeast(0)
            val execution = if (template.isTimed) {
                template.targetDurationSeconds ?: EXECUTION_SECONDS_PER_SET
            } else {
                EXECUTION_SECONDS_PER_SET
            }
            execution * sets + template.restSeconds.coerceAtLeast(0) * (sets - 1).coerceAtLeast(0)
        }

    fun format(seconds: Int): String {
        if (seconds <= 0) return "—"
        val minutes = seconds / 60.0
        return if (minutes % 1.0 == 0.0) {
            "${minutes.toInt()} min"
        } else {
            String.format(Locale.US, "%.1f min", minutes)
        }
    }
}

data class MuscleVolumeEntry(
    val muscle: MuscleGroup,
    val weightedSets: Double,
)

/**
 * Ponderación del volumen de series por músculo.
 * El músculo principal suma [primaryWeight] por serie y cada músculo secundario [secondaryWeight].
 * Con [includeIndirect] desactivado las series indirectas aportan 0.
 */
object MuscleVolumeWeighting {
    const val DEFAULT_PRIMARY_WEIGHT = 1.0
    const val DEFAULT_SECONDARY_WEIGHT = 0.5

    fun contribute(
        target: MutableMap<MuscleGroup, Double>,
        primary: MuscleGroup,
        secondary: Collection<MuscleGroup>,
        sets: Double,
        primaryWeight: Double = DEFAULT_PRIMARY_WEIGHT,
        secondaryWeight: Double = DEFAULT_SECONDARY_WEIGHT,
        includeIndirect: Boolean = true,
    ) {
        if (sets <= 0.0) return
        target[primary] = (target[primary] ?: 0.0) + sets * primaryWeight
        if (!includeIndirect) return
        secondary
            .filter { it != primary }
            .distinct()
            .forEach { muscle ->
                target[muscle] = (target[muscle] ?: 0.0) + sets * secondaryWeight
            }
    }

    fun routineVolume(
        templates: List<WorkoutRoutineExerciseEntity>,
        musclesByExercise: Map<Long, Pair<MuscleGroup, List<MuscleGroup>>>,
        primaryWeight: Double = DEFAULT_PRIMARY_WEIGHT,
        secondaryWeight: Double = DEFAULT_SECONDARY_WEIGHT,
        includeIndirect: Boolean = true,
    ): List<MuscleVolumeEntry> {
        val totals = mutableMapOf<MuscleGroup, Double>()
        templates.forEach { template ->
            val (primary, secondary) = musclesByExercise[template.exerciseId] ?: return@forEach
            contribute(
                target = totals,
                primary = primary,
                secondary = secondary,
                sets = template.targetSets.toDouble(),
                primaryWeight = primaryWeight,
                secondaryWeight = secondaryWeight,
                includeIndirect = includeIndirect,
            )
        }
        return totals.toSortedVolumeEntries()
    }

    /** Suma el volumen ponderado de todas las rutinas de una carpeta. */
    fun folderVolume(
        routines: List<WorkoutRoutineWithExercises>,
        musclesByExercise: Map<Long, Pair<MuscleGroup, List<MuscleGroup>>>,
        primaryWeight: Double = DEFAULT_PRIMARY_WEIGHT,
        secondaryWeight: Double = DEFAULT_SECONDARY_WEIGHT,
        includeIndirect: Boolean = true,
    ): List<MuscleVolumeEntry> {
        val totals = mutableMapOf<MuscleGroup, Double>()
        routines.forEach { routine ->
            routineVolume(
                templates = routine.exercises,
                musclesByExercise = musclesByExercise,
                primaryWeight = primaryWeight,
                secondaryWeight = secondaryWeight,
                includeIndirect = includeIndirect,
            ).forEach { entry ->
                totals[entry.muscle] = (totals[entry.muscle] ?: 0.0) + entry.weightedSets
            }
        }
        return totals.toSortedVolumeEntries()
    }

    private fun Map<MuscleGroup, Double>.toSortedVolumeEntries(): List<MuscleVolumeEntry> =
        map { (muscle, sets) -> MuscleVolumeEntry(muscle, sets) }
            .sortedWith(
                compareByDescending<MuscleVolumeEntry> { it.weightedSets }
                    .thenBy { it.muscle.displayName.lowercase(Locale.ROOT) }
            )
}
