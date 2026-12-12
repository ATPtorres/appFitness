package com.tapelog.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_exercises WHERE isArchived = 0 ORDER BY name COLLATE NOCASE")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM workout_exercises ORDER BY id")
    suspend fun allExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM workout_sessions ORDER BY startedAt")
    suspend fun allSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM session_exercises ORDER BY id")
    suspend fun allSessionExercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_sets ORDER BY id")
    suspend fun allSets(): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_exercises WHERE id = :id")
    suspend fun getExercise(id: Long): ExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("""
        SELECT s.id AS sessionId, s.startedAt AS startedAt, s.endedAt AS endedAt,
               e.id AS exerciseId, e.name AS exerciseName, e.primaryMuscle AS primaryMuscle,
               e.secondaryMuscles AS secondaryMuscles,
               ws.setType AS setType, ws.weightKg AS weightKg, ws.repetitions AS repetitions,
               ws.rir AS rir, ws.completedAt AS completedAt, ws.isFailure AS isFailure,
               ws.dropsCsv AS dropsCsv
        FROM workout_sets AS ws
        INNER JOIN session_exercises AS se ON se.id = ws.workoutExerciseId
        INNER JOIN workout_sessions AS s ON s.id = se.sessionId
        INNER JOIN workout_exercises AS e ON e.id = se.exerciseId
        WHERE s.status = 'COMPLETED'
          AND ws.isCompleted = 1
          AND ws.setType = 'EFFECTIVE'
          AND ws.completedAt IS NOT NULL
        ORDER BY ws.completedAt ASC
    """)
    fun observeAnalyticsSets(): Flow<List<WorkoutAnalyticsSetRow>>

    @Query("SELECT * FROM workout_sessions WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeSession(): WorkoutSessionEntity?

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY orderIndex")
    @Transaction
    suspend fun sessionExercises(sessionId: Long): List<WorkoutExerciseWithDetails>

    @Insert
    suspend fun insertSessionExercise(item: WorkoutExerciseEntity): Long

    @Update
    suspend fun updateSessionExercise(item: WorkoutExerciseEntity)

    @Query("SELECT * FROM session_exercises WHERE id = :id")
    suspend fun getSessionExercise(id: Long): WorkoutExerciseEntity?

    @Query("DELETE FROM session_exercises WHERE id = :id")
    suspend fun deleteSessionExercise(id: Long)

    @Query("UPDATE session_exercises SET orderIndex = :orderIndex WHERE id = :id")
    suspend fun updateExerciseOrder(id: Long, orderIndex: Int)

    @Query("SELECT COALESCE(MAX(orderIndex), -1) + 1 FROM session_exercises WHERE sessionId = :sessionId")
    suspend fun nextExerciseOrder(sessionId: Long): Int

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Query("SELECT * FROM workout_sets WHERE id = :id")
    suspend fun getSet(id: Long): WorkoutSetEntity?

    @Query("SELECT * FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY setNumber")
    suspend fun setsForExercise(workoutExerciseId: Long): List<WorkoutSetEntity>

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("DELETE FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun deleteSetsForExercise(workoutExerciseId: Long)

    @Query("UPDATE workout_sets SET setNumber = :setNumber WHERE id = :id")
    suspend fun updateSetNumber(id: Long, setNumber: Int)

    @Query("SELECT COALESCE(MAX(setNumber), 0) + 1 FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun nextSetNumber(workoutExerciseId: Long): Int

    @Query("""
        SELECT ws.* FROM workout_sets AS ws
        INNER JOIN session_exercises AS se ON se.id = ws.workoutExerciseId
        INNER JOIN workout_sessions AS s ON s.id = se.sessionId
        WHERE se.exerciseId = :exerciseId
          AND s.status = 'COMPLETED'
          AND s.id = (
              SELECT s2.id FROM workout_sessions AS s2
              INNER JOIN session_exercises AS se2 ON se2.sessionId = s2.id
              WHERE se2.exerciseId = :exerciseId AND s2.status = 'COMPLETED'
              ORDER BY COALESCE(s2.endedAt, s2.startedAt) DESC
              LIMIT 1
          )
        ORDER BY ws.setNumber
    """)
    suspend fun previousSets(exerciseId: Long): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): WorkoutSessionEntity?

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("SELECT * FROM workout_sessions WHERE status = 'COMPLETED' AND id != :sessionId ORDER BY COALESCE(endedAt, startedAt) DESC LIMIT 1")
    suspend fun previousCompletedSession(sessionId: Long): WorkoutSessionEntity?

    @Query("""
        SELECT s.* FROM workout_sessions AS s
        INNER JOIN session_exercises AS se ON se.sessionId = s.id
        INNER JOIN workout_sets AS ws ON ws.workoutExerciseId = se.id
        WHERE ws.id = :setId LIMIT 1
    """)
    suspend fun sessionForSet(setId: Long): WorkoutSessionEntity?

    @Query("""
        SELECT se.* FROM session_exercises AS se
        INNER JOIN workout_sets AS ws ON ws.workoutExerciseId = se.id
        WHERE ws.id = :setId LIMIT 1
    """)
    suspend fun sessionExerciseForSet(setId: Long): WorkoutExerciseEntity?

    @Query("DELETE FROM workout_sets")
    suspend fun clearSets()

    @Query("DELETE FROM session_exercises")
    suspend fun clearSessionExercises()

    @Query("DELETE FROM workout_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM workout_exercises")
    suspend fun clearExercises()
}

