package com.tapelog.app.data

import androidx.room.withTransaction
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.data.local.WorkoutDao
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutExerciseWithDetails
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(
    private val dao: WorkoutDao,
    private val database: TapelogDatabase,
) {
    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeSessions()

    suspend fun createExercise(name: String, primaryMuscle: String?, notes: String = ""): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Escribe el nombre del ejercicio." }
        require(cleanName.length <= 80) { "El nombre no puede superar 80 caracteres." }
        return dao.insertExercise(
            ExerciseEntity(name = cleanName, primaryMuscle = primaryMuscle?.trim()?.ifBlank { null }, notes = notes.trim())
        )
    }

    suspend fun archiveExercise(exercise: ExerciseEntity) {
        dao.updateExercise(exercise.copy(isArchived = true))
    }

    suspend fun startSession(unit: String): Long = database.withTransaction {
        require(dao.activeSession() == null) { "Ya existe un entrenamiento activo." }
        dao.insertSession(WorkoutSessionEntity(unit = if (unit == "LB") "LB" else "KG"))
    }

    suspend fun activeSession(): WorkoutSessionEntity? = dao.activeSession()

    suspend fun setSessionUnit(sessionId: Long, unit: String) {
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "La sesión ya está finalizada." }
        dao.updateSession(session.copy(unit = if (unit == "LB") "LB" else "KG"))
    }

    suspend fun addExercise(sessionId: Long, exerciseId: Long, restSeconds: Int = 90): Long {
        require(restSeconds in 0..3600) { "El descanso debe estar entre 0 y 3600 segundos." }
        require(dao.getSession(sessionId)?.status == WorkoutSessionEntity.STATUS_ACTIVE) {
            "No hay un entrenamiento activo."
        }
        require(dao.getExercise(exerciseId) != null) { "El ejercicio ya no está disponible." }
        val order = dao.nextExerciseOrder(sessionId)
        val itemId = dao.insertSessionExercise(
            WorkoutExerciseEntity(sessionId = sessionId, exerciseId = exerciseId, orderIndex = order, restSeconds = restSeconds)
        )
        dao.insertSet(WorkoutSetEntity(workoutExerciseId = itemId, setNumber = 1))
        return itemId
    }

    suspend fun setSupersetGroup(item: WorkoutExerciseEntity, groupId: String?) {
        dao.updateSessionExercise(item.copy(supersetGroupId = groupId))
    }

    suspend fun setExerciseRest(item: WorkoutExerciseEntity, seconds: Int) {
        require(seconds in 0..3600) { "El descanso debe estar entre 0 y 3600 segundos." }
        dao.updateSessionExercise(item.copy(restSeconds = seconds))
    }

    suspend fun saveExerciseNote(item: WorkoutExerciseEntity, note: String) {
        dao.updateSessionExercise(item.copy(notes = note.take(1000)))
    }

    suspend fun addSet(workoutExerciseId: Long): Long {
        val number = dao.nextSetNumber(workoutExerciseId)
        return dao.insertSet(WorkoutSetEntity(workoutExerciseId = workoutExerciseId, setNumber = number))
    }

    suspend fun saveSet(set: WorkoutSetEntity, displayWeight: Double?, unit: String) {
        require(displayWeight == null || (displayWeight.isFinite() && displayWeight >= 0.0)) {
            "El peso debe ser un número válido."
        }
        require(set.repetitions == null || set.repetitions >= 0) { "Las repeticiones no pueden ser negativas." }
        require(set.rpe == null || (set.rpe in 0.0..10.0)) { "El RPE debe estar entre 0 y 10." }
        require(set.rir == null || (set.rir in 0.0..10.0)) { "El RIR debe estar entre 0 y 10." }
        val kg = displayWeight?.let { if (unit == "LB") it / 2.2046226218 else it }
        dao.updateSet(set.copy(weightKg = kg))
    }

    suspend fun completeSet(setId: Long) {
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        require(latest.repetitions != null) { "Añade las repeticiones antes de completar la serie." }
        dao.updateSet(latest.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
    }

    suspend fun sessionExercises(sessionId: Long): List<WorkoutExerciseWithDetails> =
        dao.sessionExercises(sessionId)

    suspend fun previousSets(exerciseId: Long): List<WorkoutSetEntity> = dao.previousSets(exerciseId)

    suspend fun allExercisesForBackup() = dao.allExercises()
    suspend fun allSessionsForBackup() = dao.allSessions()
    suspend fun allSessionExercisesForBackup() = dao.allSessionExercises()
    suspend fun allSetsForBackup() = dao.allSets()

    suspend fun finishSession(sessionId: Long) {
        database.withTransaction {
            val session = dao.getSession(sessionId) ?: return@withTransaction
            dao.updateSession(
                session.copy(status = WorkoutSessionEntity.STATUS_COMPLETED, endedAt = System.currentTimeMillis())
            )
        }
    }

    suspend fun restoreWorkoutData(
        exercises: List<ExerciseEntity>,
        sessions: List<WorkoutSessionEntity>,
        sessionExercises: List<WorkoutExerciseEntity>,
        sets: List<WorkoutSetEntity>,
    ) {
        database.withTransaction {
            dao.clearSets()
            dao.clearSessionExercises()
            dao.clearSessions()
            dao.clearExercises()
            exercises.forEach { dao.insertExercise(it) }
            sessions.forEach { dao.insertSession(it) }
            sessionExercises.forEach { dao.insertSessionExercise(it) }
            sets.forEach { dao.insertSet(it) }
        }
    }
}
