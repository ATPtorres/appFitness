package com.tapelog.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "routine_folders")
data class RoutineFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "workout_routines",
    indices = [Index("folderId")],
)
data class WorkoutRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** Carpeta de organización; null significa «Sin carpeta». */
    val folderId: Long? = null,
)

@Entity(
    tableName = "workout_routine_exercises",
    foreignKeys = [
        ForeignKey(entity = WorkoutRoutineEntity::class, parentColumns = ["id"], childColumns = ["routineId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("routineId"), Index("exerciseId")],
)
data class WorkoutRoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val orderIndex: Int,
    val targetSets: Int = 3,
    val targetReps: String = "8-12",
    val suggestedWeightKg: Double? = null,
    val restSeconds: Int = 90,
    val supersetGroupId: String? = null,
    val notes: String = "",
    /** Modo objetivo de la rutina: repeticiones o tiempo. */
    @ColumnInfo(defaultValue = "REPS") val targetType: String = WorkoutSetEntity.TYPE_REPS,
    /** Segundos objetivo cuando [targetType] es TIME. */
    val targetDurationSeconds: Int? = null,
) {
    val isTimed: Boolean get() = targetType == WorkoutSetEntity.TYPE_TIME
}
