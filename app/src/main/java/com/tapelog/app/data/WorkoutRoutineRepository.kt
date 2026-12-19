package com.tapelog.app.data

import androidx.room.withTransaction
import com.tapelog.app.data.local.RoutineFolderEntity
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

    val folders: Flow<List<RoutineFolderEntity>> = routineDao.observeFolders()

    suspend fun createRoutine(name: String, notes: String = "", folderId: Long? = null): Long {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Escribe un nombre para la rutina." }
        require(clean.length <= 80) { "El nombre no puede superar 80 caracteres." }
        require(folderId == null || routineDao.getFolder(folderId) != null) { "La carpeta ya no existe." }
        return routineDao.insertRoutine(
            WorkoutRoutineEntity(name = clean, notes = notes.trim().take(1000), folderId = folderId)
        )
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
            WorkoutRoutineEntity(
                name = (source.name + " (copia)").take(80),
                notes = source.notes,
                folderId = source.folderId,
            )
        )
        routineDao.exercisesForRoutine(id).forEach { item ->
            routineDao.insertRoutineExercise(item.copy(id = 0, routineId = copyId))
        }
        copyId
    }

    suspend fun deleteRoutine(id: Long) = routineDao.deleteRoutine(id)

    // Carpetas
    suspend fun createFolder(name: String): Long {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Escribe un nombre para la carpeta." }
        require(clean.length <= 60) { "El nombre de la carpeta no puede superar 60 caracteres." }
        require(routineDao.allFolders().none { it.name.equals(clean, ignoreCase = true) }) {
            "Ya existe una carpeta con ese nombre."
        }
        return routineDao.insertFolder(RoutineFolderEntity(name = clean))
    }

    suspend fun renameFolder(id: Long, name: String) {
        val folder = routineDao.getFolder(id) ?: error("No se encontró la carpeta.")
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Escribe un nombre para la carpeta." }
        require(clean.length <= 60) { "El nombre de la carpeta no puede superar 60 caracteres." }
        require(routineDao.allFolders().none { it.id != id && it.name.equals(clean, ignoreCase = true) }) {
            "Ya existe una carpeta con ese nombre."
        }
        routineDao.updateFolder(folder.copy(name = clean, updatedAt = System.currentTimeMillis()))
    }

    /**
     * Elimina la carpeta sin borrar rutinas: las rutinas vuelven a «Sin carpeta».
     */
    suspend fun deleteFolder(id: Long) = database.withTransaction {
        routineDao.getFolder(id) ?: error("No se encontró la carpeta.")
        routineDao.detachRoutinesFromFolder(id)
        routineDao.deleteFolder(id)
    }

    suspend fun setRoutineFolder(routineId: Long, folderId: Long?) = database.withTransaction {
        val routine = routineDao.getRoutine(routineId) ?: error("No se encontró la rutina.")
        require(folderId == null || routineDao.getFolder(folderId) != null) { "La carpeta ya no existe." }
        routineDao.updateRoutine(routine.copy(folderId = folderId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun addExercise(
        routineId: Long,
        exerciseId: Long,
        sets: Int = 3,
        reps: String = "8-12",
        weightKg: Double? = null,
        restSeconds: Int = 90,
        targetType: String = WorkoutSetEntity.TYPE_REPS,
        targetDurationSeconds: Int? = null,
    ) {
        require(routineDao.getRoutine(routineId) != null) { "No se encontró la rutina." }
        require(workoutDao.getExercise(exerciseId)?.isArchived == false) { "Selecciona un ejercicio activo." }
        require(sets in 1..20) { "Las series deben estar entre 1 y 20." }
        require(targetType == WorkoutSetEntity.TYPE_REPS || targetType == WorkoutSetEntity.TYPE_TIME) {
            "El modo de la rutina no es válido."
        }
        if (targetType == WorkoutSetEntity.TYPE_TIME) {
            require(targetDurationSeconds != null && targetDurationSeconds in 1..86_400) {
                "Indica una duración objetivo entre 1 y 86400 segundos."
            }
        } else {
            require(reps.isNotBlank() && reps.length <= 20) { "Indica un objetivo de repeticiones válido." }
        }
        require(weightKg == null || (weightKg.isFinite() && weightKg >= 0.0)) { "Peso sugerido inválido." }
        require(restSeconds in 0..3600) { "El descanso debe estar entre 0 y 3600 segundos." }
        val order = routineDao.exercisesForRoutine(routineId).size
        routineDao.insertRoutineExercise(
            WorkoutRoutineExerciseEntity(
                routineId = routineId, exerciseId = exerciseId, orderIndex = order,
                targetSets = sets,
                targetReps = if (targetType == WorkoutSetEntity.TYPE_TIME) "" else reps.trim(),
                suggestedWeightKg = weightKg,
                restSeconds = restSeconds,
                targetType = targetType,
                targetDurationSeconds = targetDurationSeconds.takeIf { targetType == WorkoutSetEntity.TYPE_TIME },
            )
        )
        touch(routineId)
    }

    /**
     * Editar la configuración de un ejercicio dentro de una rutina:
     * series, reps, peso sugerido, descanso y modo (reps o tiempo).
     */
    suspend fun updateRoutineExercise(
        item: WorkoutRoutineExerciseEntity,
        sets: Int,
        reps: String,
        weightKg: Double?,
        restSeconds: Int,
        targetType: String = WorkoutSetEntity.TYPE_REPS,
        targetDurationSeconds: Int? = null,
    ) {
        require(routineDao.getRoutine(item.routineId) != null) { "No se encontró la rutina." }
        require(sets in 1..20) { "Las series deben estar entre 1 y 20." }
        require(targetType == WorkoutSetEntity.TYPE_REPS || targetType == WorkoutSetEntity.TYPE_TIME) {
            "El modo de la rutina no es válido."
        }
        if (targetType == WorkoutSetEntity.TYPE_TIME) {
            require(targetDurationSeconds != null && targetDurationSeconds in 1..86_400) {
                "Indica una duración objetivo entre 1 y 86400 segundos."
            }
        } else {
            require(reps.isNotBlank() && reps.length <= 20) { "Indica un objetivo de repeticiones válido." }
        }
        require(weightKg == null || (weightKg.isFinite() && weightKg >= 0.0)) { "Peso sugerido inválido." }
        require(restSeconds in 0..3600) { "El descanso debe estar entre 0 y 3600 segundos." }
        routineDao.updateRoutineExercise(
            item.copy(
                targetSets = sets,
                targetReps = if (targetType == WorkoutSetEntity.TYPE_TIME) "" else reps.trim(),
                suggestedWeightKg = weightKg,
                restSeconds = restSeconds,
                targetType = targetType,
                targetDurationSeconds = targetDurationSeconds.takeIf { targetType == WorkoutSetEntity.TYPE_TIME },
            )
        )
        touch(item.routineId)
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
                        durationSeconds = template.targetDurationSeconds.takeIf { template.isTimed },
                        trackingType = template.targetType,
                    )
                )
            }
        }
        sessionId
    }

    suspend fun allRoutinesForBackup() = routineDao.allRoutinesForBackup()
    suspend fun allRoutineExercisesForBackup() = routineDao.allRoutineExercisesForBackup()
    suspend fun allFoldersForBackup() = routineDao.allFolders()

    suspend fun restore(
        folders: List<RoutineFolderEntity>,
        routines: List<WorkoutRoutineEntity>,
        exercises: List<WorkoutRoutineExerciseEntity>,
    ) {
        database.withTransaction {
            routineDao.clearAllRoutineExercises()
            routineDao.clearAllRoutines()
            routineDao.clearAllFolders()
            folders.forEach { routineDao.insertFolder(it) }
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
