package com.tapelog.app.domain

import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineWithExercises
import java.util.Locale

/**
 * Exportación de rutinas y carpetas completas en texto plano.
 * Comparte la ponderación muscular y el modo de volumen indirecto con la UI.
 */
object RoutinePlainTextExporter {
    const val ROUTINE_DIVIDER = "--------------------------"
    const val SECTION_DIVIDER = "---------------------------"
    const val FOLDER_DIVIDER = "========================================"

    fun routineText(
        routine: WorkoutRoutineWithExercises,
        exercises: List<ExerciseEntity>,
        primaryWeight: Double = MuscleVolumeWeighting.DEFAULT_PRIMARY_WEIGHT,
        secondaryWeight: Double = MuscleVolumeWeighting.DEFAULT_SECONDARY_WEIGHT,
        includeIndirect: Boolean = true,
    ): String {
        val byId = exercises.associateBy { it.id }
        val ordered = routine.exercises.sortedBy { it.orderIndex }
        val musclesByExercise = ordered.mapNotNull { template ->
            byId[template.exerciseId]?.let { exercise ->
                template.exerciseId to (exercise.muscleGroup to exercise.secondaryMuscleGroups)
            }
        }.toMap()
        val volumeEntries = MuscleVolumeWeighting.routineVolume(
            templates = ordered,
            musclesByExercise = musclesByExercise,
            primaryWeight = primaryWeight,
            secondaryWeight = secondaryWeight,
            includeIndirect = includeIndirect,
        )
        val duration = RoutineDurationEstimator.estimateSeconds(ordered)
        val totalSets = ordered.sumOf { it.targetSets }
        val totalExercises = ordered.size
        val volumeKg = estimatedVolumeKg(ordered)
        val mode = if (includeIndirect) "ON" else "OFF"

        return buildString {
            appendLine(routine.routine.name)
            appendLine(ROUTINE_DIVIDER)
            appendLine("Ejercicios de la rutina:")
            if (ordered.isEmpty()) {
                appendLine("- Sin ejercicios")
            } else {
                ordered.forEach { template ->
                    val exerciseName = byId[template.exerciseId]?.name ?: "Ejercicio"
                    val target = if (template.isTimed) {
                        "x${template.targetDurationSeconds ?: 0}s"
                    } else {
                        "x${template.targetReps} reps"
                    }
                    appendLine("- ${template.targetSets} series $exerciseName $target - ${template.restSeconds}seg rest.")
                }
            }
            appendLine()
            appendLine("Series por grupo muscular (ponderado) [indirecto: $mode]:")
            if (volumeEntries.isEmpty()) {
                appendLine("- Sin series")
            } else {
                volumeEntries.forEach { entry ->
                    appendLine("- ${entry.muscle.displayName}: ${formatDecimal(entry.weightedSets)}")
                }
            }
            appendLine()
            appendLine(SECTION_DIVIDER)
            appendLine("Duración estimada de la rutina: ${RoutineDurationEstimator.format(duration)}")
            appendLine("Series totales: $totalSets")
            appendLine("Ejercicios totales: $totalExercises")
            append("Volumen en kg: ${formatDecimal(volumeKg)}")
        }
    }

    fun folderText(
        folderName: String,
        routines: List<WorkoutRoutineWithExercises>,
        exercises: List<ExerciseEntity>,
        primaryWeight: Double = MuscleVolumeWeighting.DEFAULT_PRIMARY_WEIGHT,
        secondaryWeight: Double = MuscleVolumeWeighting.DEFAULT_SECONDARY_WEIGHT,
        includeIndirect: Boolean = true,
    ): String {
        if (routines.isEmpty()) return "La carpeta «$folderName» no tiene rutinas."

        val blocks = routines.map { routine ->
            routineText(
                routine = routine,
                exercises = exercises,
                primaryWeight = primaryWeight,
                secondaryWeight = secondaryWeight,
                includeIndirect = includeIndirect,
            )
        }
        val musclesByExercise = exercises.associate { exercise ->
            exercise.id to (exercise.muscleGroup to exercise.secondaryMuscleGroups)
        }
        val allTemplates = routines.flatMap { it.exercises }
        val totalSeconds = routines.sumOf { RoutineDurationEstimator.estimateSeconds(it.exercises) }
        val totalSets = allTemplates.sumOf { it.targetSets }
        val totalExercises = allTemplates.size
        val totalVolumeKg = routines.sumOf { estimatedVolumeKg(it.exercises) }
        val volumeEntries = MuscleVolumeWeighting.folderVolume(
            routines = routines,
            musclesByExercise = musclesByExercise,
            primaryWeight = primaryWeight,
            secondaryWeight = secondaryWeight,
            includeIndirect = includeIndirect,
        )
        val mode = if (includeIndirect) "ON" else "OFF"

        return buildString {
            append(blocks.joinToString("\n\n$FOLDER_DIVIDER\n\n"))
            appendLine()
            appendLine()
            appendLine(FOLDER_DIVIDER)
            appendLine("RESUMEN CONSOLIDADO DE LA CARPETA")
            appendLine("«$folderName»")
            appendLine(SECTION_DIVIDER)
            appendLine("Rutinas totales: ${routines.size}")
            appendLine("Duración estimada de la carpeta: ${RoutineDurationEstimator.format(totalSeconds)}")
            appendLine("Series totales: $totalSets")
            appendLine("Ejercicios totales: $totalExercises")
            appendLine("Volumen en kg: ${formatDecimal(totalVolumeKg)}")
            appendLine("Series por grupo muscular (ponderado) [indirecto: $mode]:")
            if (volumeEntries.isEmpty()) {
                appendLine("- Sin series")
            } else {
                volumeEntries.forEachIndexed { index, entry ->
                    append("- ${entry.muscle.displayName}: ${formatDecimal(entry.weightedSets)}")
                    if (index < volumeEntries.lastIndex) appendLine()
                }
            }
        }
    }

    /** Volumen estimado en kg a partir del peso sugerido, series y repeticiones objetivo. */
    fun estimatedVolumeKg(templates: List<WorkoutRoutineExerciseEntity>): Double =
        templates.sumOf { template ->
            if (template.isTimed) return@sumOf 0.0
            val weight = template.suggestedWeightKg ?: 0.0
            val reps = parseTargetReps(template.targetReps)
            weight * template.targetSets.coerceAtLeast(0) * reps
        }

    /** Interpreta repeticiones simples o rangos (p. ej. "8-12" usa el punto medio). */
    fun parseTargetReps(targetReps: String): Double {
        val numbers = Regex("\\d+(?:[.,]\\d+)?").findAll(targetReps)
            .mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }
            .toList()
        return when {
            numbers.isEmpty() -> 0.0
            numbers.size >= 2 -> (numbers[0] + numbers[1]) / 2.0
            else -> numbers[0]
        }
    }

    private fun formatDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value)
}
