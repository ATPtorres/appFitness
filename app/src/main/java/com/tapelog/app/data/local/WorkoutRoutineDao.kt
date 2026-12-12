package com.tapelog.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class WorkoutRoutineWithExercises(
    @androidx.room.Embedded val routine: WorkoutRoutineEntity,
    @androidx.room.Relation(parentColumn = "id", entityColumn = "routineId")
    val exercises: List<WorkoutRoutineExerciseEntity>,
)

@Dao
interface WorkoutRoutineDao {
    @Transaction
    @Query("SELECT * FROM workout_routines ORDER BY updatedAt DESC")
    fun observeRoutines(): Flow<List<WorkoutRoutineWithExercises>>

    @Query("SELECT * FROM routine_folders ORDER BY name COLLATE NOCASE")
    fun observeFolders(): Flow<List<RoutineFolderEntity>>

    @Query("SELECT * FROM routine_folders ORDER BY name COLLATE NOCASE")
    suspend fun allFolders(): List<RoutineFolderEntity>

    @Query("SELECT * FROM routine_folders WHERE id = :id")
    suspend fun getFolder(id: Long): RoutineFolderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFolder(folder: RoutineFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: RoutineFolderEntity)

    @Query("DELETE FROM routine_folders WHERE id = :id")
    suspend fun deleteFolder(id: Long)

    @Query("UPDATE workout_routines SET folderId = NULL, updatedAt = :updatedAt WHERE folderId = :folderId")
    suspend fun detachRoutinesFromFolder(folderId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM workout_routines WHERE id = :id")
    suspend fun getRoutine(id: Long): WorkoutRoutineEntity?

    @Query("SELECT * FROM workout_routine_exercises WHERE routineId = :routineId ORDER BY orderIndex")
    suspend fun exercisesForRoutine(routineId: Long): List<WorkoutRoutineExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoutine(routine: WorkoutRoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: WorkoutRoutineEntity)

    @Query("DELETE FROM workout_routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM workout_routine_exercises WHERE routineId = :routineId")
    suspend fun clearRoutineExercises(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoutineExercise(item: WorkoutRoutineExerciseEntity): Long

    @Update
    suspend fun updateRoutineExercise(item: WorkoutRoutineExerciseEntity)

    @Query("DELETE FROM workout_routine_exercises WHERE id = :id")
    suspend fun deleteRoutineExercise(id: Long)

    @Query("SELECT * FROM workout_routines ORDER BY id")
    suspend fun allRoutinesForBackup(): List<WorkoutRoutineEntity>

    @Query("SELECT * FROM workout_routine_exercises ORDER BY routineId, orderIndex")
    suspend fun allRoutineExercisesForBackup(): List<WorkoutRoutineExerciseEntity>

    @Query("DELETE FROM workout_routine_exercises")
    suspend fun clearAllRoutineExercises()

    @Query("DELETE FROM workout_routines")
    suspend fun clearAllRoutines()

    @Query("DELETE FROM routine_folders")
    suspend fun clearAllFolders()
}
