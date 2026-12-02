package com.tapelog.app.data

import android.content.Context
import androidx.room.withTransaction
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.data.local.WorkoutDao
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutExerciseWithDetails
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.WorkoutSummary
import kotlinx.coroutines.flow.Flow

class WorkoutRepository(
    private val dao: WorkoutDao,
    private val database: TapelogDatabase,
    private val context: Context,
) {
    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeSessions()
    val analyticsRows = dao.observeAnalyticsSets()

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

    fun syncRestTimer(session: WorkoutSessionEntity) {
        if (session.status == WorkoutSessionEntity.STATUS_ACTIVE && session.pausedAt == null && session.restEndAt != null) {
            RestTimerNotifications.schedule(context, session.id, session.restEndAt)
        } else {
            RestTimerNotifications.cancel(context)
        }
    }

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
            WorkoutExerciseEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                orderIndex = order,
                restSeconds = restSeconds,
            )
        )
        dao.insertSet(WorkoutSetEntity(workoutExerciseId = itemId, setNumber = 1))
        return itemId
    }

    suspend fun setExerciseGroup(item: WorkoutExerciseEntity, groupId: String?) {
        dao.updateSessionExercise(item.copy(supersetGroupId = groupId?.trim()?.takeIf { it.isNotEmpty() }))
    }

    suspend fun reorderExercises(sessionId: Long, orderedIds: List<Long>) = database.withTransaction {
        val current = dao.sessionExercises(sessionId).map { it.workoutExercise }
        require(orderedIds.size == current.size && orderedIds.toSet() == current.map { it.id }.toSet()) {
            "El orden de ejercicios no es válido."
        }
        orderedIds.forEachIndexed { index, id -> dao.updateExerciseOrder(id, index) }
    }

    suspend fun duplicateSession(sessionId: Long, unit: String): Long = database.withTransaction {
        require(dao.activeSession() == null) { "Ya existe un entrenamiento activo." }
        val source = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        val newId = dao.insertSession(WorkoutSessionEntity(unit = if (unit == "LB") "LB" else "KG", notes = "Copia de entrenamiento"))
        dao.sessionExercises(sessionId).forEach { detail ->
            val newExerciseId = dao.insertSessionExercise(detail.workoutExercise.copy(id = 0, sessionId = newId))
            detail.sets.forEach { set ->
                dao.insertSet(set.copy(id = 0, workoutExerciseId = newExerciseId, isCompleted = false, completedAt = null))
            }
        }
        newId
    }

    suspend fun summaryForSession(sessionId: Long): WorkoutSummary {
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        val items = dao.sessionExercises(sessionId)
        val previousSessionId = dao.allSessions()
            .filter { it.status == WorkoutSessionEntity.STATUS_COMPLETED && it.id != sessionId }
            .maxByOrNull { it.endedAt ?: it.startedAt }?.id
        val historicalExercises = dao.allSessionExercises()
            .filter { it.sessionId == previousSessionId }
            .associateBy { it.exerciseId }
        val historicalSets = dao.allSets().groupBy { it.workoutExerciseId }
        fun volume(sets: List<WorkoutSetEntity>) = sets.filter { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE }
            .sumOf { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) }
        val sets = items.flatMap { it.sets }.filter { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE }
        val previous = dao.previousCompletedSession(sessionId)?.let { old ->
            val oldItems = dao.sessionExercises(old.id)
            volume(oldItems.flatMap { it.sets }) to oldItems.flatMap { it.sets }.count { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE }
        }
        val records = items.sumOf { current ->
            val historicalItem = historicalExercises[current.exercise.id]
            val best = historicalItem?.let { historicalSets[it.id].orEmpty() }
                ?.maxOfOrNull { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) } ?: 0.0
            current.sets.count { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE && (it.weightKg ?: 0.0) * (it.repetitions ?: 0) > best }
        }
        return WorkoutSummary(
            durationMillis = ((session.endedAt ?: System.currentTimeMillis()) - session.startedAt - session.totalPausedMillis).coerceAtLeast(0),
            volumeKg = volume(items.flatMap { it.sets }), completedSets = sets.size, records = records,
            previousVolumeKg = previous?.first, previousCompletedSets = previous?.second,
        )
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
        require(set.rpe == null || set.rpe in 0.0..10.0) { "El RPE debe estar entre 0 y 10." }
        require(set.rir == null || set.rir in 0.0..10.0) { "El RIR debe estar entre 0 y 10." }
        val kg = displayWeight?.let { if (unit == "LB") it / 2.2046226218 else it }
        dao.updateSet(set.copy(weightKg = kg))
    }

    suspend fun completeSet(setId: Long): WorkoutSessionEntity {
        val updated = database.withTransaction {
            val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
            require(latest.repetitions != null) { "Añade las repeticiones antes de completar la serie." }
            require(!latest.isCompleted) { "Esta serie ya está completada." }
            val now = System.currentTimeMillis()
            val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
            require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
            require(session.pausedAt == null) { "Reanuda el entrenamiento antes de completar una serie." }
            val exercise = dao.sessionExerciseForSet(setId) ?: error("No se encontró el ejercicio.")
            dao.updateSet(latest.copy(isCompleted = true, completedAt = now))
            session.copy(
                restEndAt = if (exercise.restSeconds > 0 && session.pausedAt == null) now + exercise.restSeconds * 1000L else null,
                restRemainingMillis = if (exercise.restSeconds > 0 && session.pausedAt != null) exercise.restSeconds * 1000L else null,
            ).also { dao.updateSession(it) }
        }
        syncRestTimer(updated)
        return updated
    }

    suspend fun pauseSession(sessionId: Long): WorkoutSessionEntity {
        val updated = database.withTransaction {
            val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
            require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "La sesión ya está finalizada." }
            if (session.pausedAt != null) return@withTransaction session
            val now = System.currentTimeMillis()
            val remaining = session.restEndAt?.let { (it - now).coerceAtLeast(0L) }
            session.copy(
                pausedAt = now,
                restEndAt = null,
                restRemainingMillis = remaining ?: session.restRemainingMillis,
            ).also { dao.updateSession(it) }
        }
        syncRestTimer(updated)
        return updated
    }

    suspend fun resumeSession(sessionId: Long): WorkoutSessionEntity {
        val updated = database.withTransaction {
            val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
            require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "La sesión ya está finalizada." }
            val pausedAt = session.pausedAt ?: return@withTransaction session
            val now = System.currentTimeMillis()
            val remaining = session.restRemainingMillis
            session.copy(
                pausedAt = null,
                totalPausedMillis = session.totalPausedMillis + (now - pausedAt).coerceAtLeast(0L),
                restEndAt = remaining?.takeIf { it > 0L }?.let { now + it },
                restRemainingMillis = null,
            ).also { dao.updateSession(it) }
        }
        syncRestTimer(updated)
        return updated
    }

    suspend fun pauseRest(sessionId: Long): WorkoutSessionEntity {
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        val endAt = session.restEndAt ?: return session
        val updated = session.copy(
            restEndAt = null,
            restRemainingMillis = (endAt - System.currentTimeMillis()).coerceAtLeast(0L),
        )
        dao.updateSession(updated)
        syncRestTimer(updated)
        return updated
    }

    suspend fun resumeRest(sessionId: Long): WorkoutSessionEntity {
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        require(session.pausedAt == null) { "Reanuda primero el entrenamiento." }
        val remaining = session.restRemainingMillis ?: return session
        val updated = session.copy(
            restEndAt = remaining.takeIf { it > 0L }?.let { System.currentTimeMillis() + it },
            restRemainingMillis = null,
        )
        dao.updateSession(updated)
        syncRestTimer(updated)
        return updated
    }

    suspend fun adjustRest(sessionId: Long, deltaSeconds: Int): WorkoutSessionEntity {
        require(deltaSeconds in -3600..3600)
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        val now = System.currentTimeMillis()
        val delta = deltaSeconds * 1000L
        val updated = when {
            session.restEndAt != null -> {
                val next = (session.restEndAt + delta).coerceAtLeast(now)
                session.copy(restEndAt = next.takeIf { it > now })
            }
            session.restRemainingMillis != null -> {
                val next = (session.restRemainingMillis + delta).coerceAtLeast(0L)
                session.copy(restRemainingMillis = next.takeIf { it > 0L })
            }
            else -> session
        }
        dao.updateSession(updated)
        syncRestTimer(updated)
        return updated
    }

    suspend fun skipRest(sessionId: Long): WorkoutSessionEntity {
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        val updated = session.copy(restEndAt = null, restRemainingMillis = null)
        dao.updateSession(updated)
        syncRestTimer(updated)
        return updated
    }

    suspend fun clearExpiredRest(sessionId: Long): WorkoutSessionEntity? {
        val session = dao.getSession(sessionId) ?: return null
        if (session.restEndAt != null && session.restEndAt <= System.currentTimeMillis()) {
            val updated = session.copy(restEndAt = null, restRemainingMillis = null)
            dao.updateSession(updated)
            syncRestTimer(updated)
            return updated
        }
        return session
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
                session.copy(
                    status = WorkoutSessionEntity.STATUS_COMPLETED,
                    endedAt = System.currentTimeMillis(),
                    pausedAt = null,
                    restEndAt = null,
                    restRemainingMillis = null,
                )
            )
        }
        RestTimerNotifications.cancel(context)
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

