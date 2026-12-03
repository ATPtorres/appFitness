package com.tapelog.app.data

import androidx.room.withTransaction
import com.tapelog.app.data.local.WorkoutDao
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutRoutineDao
import com.tapelog.app.data.local.WorkoutRoutineEntity
import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.data.local.TapelogDatabase
import kotlinx.coroutines.flow.Flow

class WorkoutRoutineRepository(
    private val routineDao: WorkoutRoutineDao,
    private val workoutDao: WorkoutDao,
    private val database: TapelogDatabase,
) {
    val routines: Flow<List<com.tapelog.app.data.local.WorkoutRoutineWithExercises>> =
        routineDao.observeRoutines()

    suspend fun createRoutine(name: String, notes: String = ""): Long {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Escribe un nombre para la rutina." }
        require(clean.length <= 80) { "El nombre no puede superar 80 caracteres." }
        return routineDao.insertRoutine(WorkoutRoutineEntity(name = clean, notes = notes.trim().take(1000)))
    }

    suspend fun renameRoutine(id: Long, name: String, notes: String) {
        val old = routineDao.getRoutine(id) ?: error("No se encontró la rutina.")
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 80) { "El nombre debe tener entre 1 y 80 caracteres." }
        routineDao.updateRoutine(old.copy(name = clean, notes = notes.trim().take(1000), updatedAt = System.currentTimeMillis()))
    }

    suspend fun duplicateRoutine(id: Long): Long = database.withTransaction {
        val source = routineDao.getRoutine(id) ?: error("No se encontró la rutina.")
        val copyId = routineDao.insertRoutine(
            WorkoutRoutineEntity(name = (source.name + " (copia)").take(80), notes = source.notes)
        )
        routineDao.exercisesForRoutine(id).forEach { item ->
            routineDao.insertRoutineExercise(item.copy(id = 0, routineId = copyId))
        }
        copyId
    }

    suspend fun deleteRoutine(id: Long) = routineDao.deleteRoutine(id)

    suspend fun addExercise(
        routineId: Long,
        exerciseId: Long,
        sets: Int = 3,
        reps: String = "8-12",
        weightKg: Double? = null,
        restSeconds: Int = 90,
    ) {
        require(routineDao.getRoutine(routineId) != null) { "No se encontró la rutina." }
        require(workoutDao.getExercise(exerciseId)?.isArchived == false) { "Selecciona un ejercicio activo." }
        require(sets in 1..20) { "Las series deben estar entre 1 y 20." }
        require(reps.isNotBlank() && reps.length <= 20) { "Indica un objetivo de repeticiones válido." }
        require(weightKg == null || (weightKg.isFinite() && weightKg >= 0.0)) { "Peso sugerido inválido." }
        require(restSeconds in 0..3600) { "El descanso debe estar entre 0 y 3600 segundos." }
        val order = routineDao.exercisesForRoutine(routineId).size
        routineDao.insertRoutineExercise(
            WorkoutRoutineExerciseEntity(
                routineId = routineId, exerciseId = exerciseId, orderIndex = order,
                targetSets = sets, targetReps = reps.trim(), suggestedWeightKg = weightKg,
                restSeconds = restSeconds,
            )
        )
        touch(routineId)
    }

    suspend fun toggleSuperset(routineId: Long, itemId: Long) {
        val items = routineDao.exercisesForRoutine(routineId).sortedBy { it.orderIndex }
        val index = items.indexOfFirst { it.id == itemId }
        require(index >= 0 && index + 1 < items.size) { "Añade otro ejercicio debajo para formar una superserie." }
        val first = items[index]
        val second = items[index + 1]
        val group = first.supersetGroupId ?: second.supersetGroupId ?: "RT-$routineId-${first.id}"
        val remove = first.supersetGroupId != null && first.supersetGroupId == second.supersetGroupId
        routineDao.updateRoutineExercise(first.copy(supersetGroupId = if (remove) null else group))
        routineDao.updateRoutineExercise(second.copy(supersetGroupId = if (remove) null else group))
        touch(routineId)
    }

    suspend fun removeExercise(item: WorkoutRoutineExerciseEntity) = database.withTransaction {
        routineDao.deleteRoutineExercise(item.id)
        routineDao.exercisesForRoutine(item.routineId).forEachIndexed { index, entry ->
            routineDao.updateRoutineExercise(entry.copy(orderIndex = index))
        }
        touch(item.routineId)
    }

    suspend fun reorder(routineId: Long, orderedIds: List<Long>) = database.withTransaction {
        val current = routineDao.exercisesForRoutine(routineId)
        require(orderedIds.size == current.size && orderedIds.toSet() == current.map { it.id }.toSet()) {
            "El orden de ejercicios no es válido."
        }
        orderedIds.forEachIndexed { index, id ->
            val item = current.first { it.id == id }
            routineDao.updateRoutineExercise(item.copy(orderIndex = index))
        }
        touch(routineId)
    }

    suspend fun startRoutine(routineId: Long, unit: String): Long = database.withTransaction {
        require(workoutDao.activeSession() == null) { "Ya existe un entrenamiento activo." }
        val routine = routineDao.getRoutine(routineId) ?: error("No se encontró la rutina.")
        val templates = routineDao.exercisesForRoutine(routineId)
        require(templates.isNotEmpty()) { "Añade ejercicios antes de iniciar esta rutina." }
        val sessionUnit = if (unit == "LB") "LB" else "KG"
        val sessionId = workoutDao.insertSession(WorkoutSessionEntity(unit = sessionUnit, notes = "Rutina: ${routine.name}"))
        templates.sortedBy { it.orderIndex }.forEach { template ->
            val exercise = workoutDao.getExercise(template.exerciseId)
            val sessionExerciseId = workoutDao.insertSessionExercise(
                WorkoutExerciseEntity(
                    sessionId = sessionId,
                    exerciseId = template.exerciseId,
                    orderIndex = template.orderIndex,
                    notes = template.notes,
                    supersetGroupId = template.supersetGroupId,
                    restSeconds = template.restSeconds,
                    unit = exercise?.preferredUnit ?: sessionUnit,
                )
            )
            repeat(template.targetSets) { index ->
                workoutDao.insertSet(
                    WorkoutSetEntity(
                        workoutExerciseId = sessionExerciseId,
                        setNumber = index + 1,
                        weightKg = template.suggestedWeightKg,
                    )
                )
            }
        }
        sessionId
    }

    suspend fun allRoutinesForBackup() = routineDao.allRoutinesForBackup()
    suspend fun allRoutineExercisesForBackup() = routineDao.allRoutineExercisesForBackup()

    suspend fun restore(routines: List<WorkoutRoutineEntity>, exercises: List<WorkoutRoutineExerciseEntity>) {
        database.withTransaction {
            routineDao.clearAllRoutineExercises()
            routineDao.clearAllRoutines()
            routines.forEach { routineDao.insertRoutine(it) }
            exercises.forEach { routineDao.insertRoutineExercise(it) }
        }
    }

    private suspend fun touch(id: Long) {
        routineDao.getRoutine(id)?.let {
            routineDao.updateRoutine(it.copy(updatedAt = System.currentTimeMillis()))
        }
    }
}
