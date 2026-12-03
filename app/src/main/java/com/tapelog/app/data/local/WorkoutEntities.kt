package com.tapelog.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.WeightUnit

@Entity(
    tableName = "workout_exercises",
    indices = [Index("name")],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Identificador estable de [MuscleGroup]; obligatorio desde la versión 7. */
    val primaryMuscle: String = MuscleGroup.DEFAULT.name,
    val notes: String = "",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Unidad preferida del ejercicio (KG/LB), persistida entre sesiones. */
    @ColumnInfo(defaultValue = "'KG'") val preferredUnit: String = "KG",
) {
    /** Vista tipada del grupo muscular almacenado. */
    val muscleGroup: MuscleGroup get() = MuscleGroup.fromLegacy(primaryMuscle)
    val unit: WeightUnit get() = if (preferredUnit == "LB") WeightUnit.LB else WeightUnit.KG
}

@Entity(
    tableName = "workout_sessions",
    indices = [Index("startedAt"), Index("status")],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val status: String = STATUS_ACTIVE,
    val unit: String = "KG",
    val notes: String = "",
    val pausedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val totalPausedMillis: Long = 0,
    val restEndAt: Long? = null,
    val restRemainingMillis: Long? = null,
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}

@Entity(
    tableName = "session_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val orderIndex: Int,
    val notes: String = "",
    val supersetGroupId: String? = null,
    @ColumnInfo(defaultValue = "90") val restSeconds: Int = 90,
    /** Unidad de visualización de este ejercicio dentro de la sesión. */
    @ColumnInfo(defaultValue = "'KG'") val unit: String = "KG",
) {
    val weightUnit: WeightUnit get() = if (unit == "LB") WeightUnit.LB else WeightUnit.KG
}

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutExerciseId")],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutExerciseId: Long,
    val setNumber: Int,
    /** El peso siempre se almacena en kg; la interfaz convierte a la unidad del ejercicio. */
    val weightKg: Double? = null,
    val repetitions: Int? = null,
    /** Único indicador de esfuerzo: repeticiones en reserva. */
    val rir: Double? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    @ColumnInfo(defaultValue = "'EFFECTIVE'") val setType: String = TYPE_EFFECTIVE,
) {
    val isWarmup: Boolean get() = setType == TYPE_WARMUP
    val hasData: Boolean get() = weightKg != null || repetitions != null || rir != null
    val volumeKg: Double get() = if (isCompleted && !isWarmup) (weightKg ?: 0.0) * (repetitions ?: 0) else 0.0
    val estimatedOneRmKg: Double?
        get() {
            val weight = weightKg ?: return null
            val reps = repetitions ?: return null
            return if (weight > 0.0 && reps in 1..30) weight * (1.0 + reps / 30.0) else null
        }

    companion object {
        const val TYPE_WARMUP = "WARMUP"
        const val TYPE_EFFECTIVE = "EFFECTIVE"
    }
}

data class WorkoutExerciseWithDetails(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    val sets: List<WorkoutSetEntity>,
)
