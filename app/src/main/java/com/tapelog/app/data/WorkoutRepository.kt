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
import com.tapelog.app.domain.CatalogClassification
import com.tapelog.app.domain.DEFAULT_EXERCISES
import com.tapelog.app.domain.MAX_EXERCISE_DESCRIPTION_LENGTH
import com.tapelog.app.domain.SeedExercise
import com.tapelog.app.domain.V13_CATALOG_CLASSIFICATIONS
import com.tapelog.app.domain.WorkoutSummary
import com.tapelog.app.domain.model.ExerciseCategory
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.SetDrop
import com.tapelog.app.domain.model.SetDrops
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class WorkoutRepository(
    private val dao: WorkoutDao,
    private val database: TapelogDatabase,
    private val context: Context,
) {
    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeSessions()
    val analyticsRows = dao.observeAnalyticsSets()

    suspend fun createExercise(
        name: String,
        primaryMuscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup> = emptyList(),
        notes: String = "",
        preferredUnit: String = "KG",
        category: ExerciseCategory = ExerciseCategory.DEFAULT,
        description: String = "",
    ): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Escribe el nombre del ejercicio." }
        require(cleanName.length <= 80) { "El nombre no puede superar 80 caracteres." }
        return dao.insertExercise(
            ExerciseEntity(
                name = cleanName,
                primaryMuscle = primaryMuscle.name,
                notes = notes.trim(),
                description = normalizeDescription(description),
                preferredUnit = normalizedUnit(preferredUnit),
                secondaryMuscles = MuscleGroup.toCsv(secondaryMuscles.filter { it != primaryMuscle }),
                category = category.name,
            )
        )
    }

    /** Actualiza nombre, músculos, descripción, categoría y unidad sin perder el historial asociado al ejercicio. */
    suspend fun updateExercise(
        exercise: ExerciseEntity,
        name: String,
        primaryMuscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup>,
        preferredUnit: String,
        category: ExerciseCategory,
        description: String = exercise.description,
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Escribe el nombre del ejercicio." }
        require(cleanName.length <= 80) { "El nombre no puede superar 80 caracteres." }
        dao.updateExercise(
            exercise.copy(
                name = cleanName,
                primaryMuscle = primaryMuscle.name,
                secondaryMuscles = MuscleGroup.toCsv(secondaryMuscles.filter { it != primaryMuscle }),
                description = normalizeDescription(description),
                preferredUnit = normalizedUnit(preferredUnit),
                category = category.name,
            )
        )
    }

    suspend fun archiveExercise(exercise: ExerciseEntity) {
        dao.updateExercise(exercise.copy(isArchived = true))
    }

    /**
     * Carga el catálogo de fábrica ([DEFAULT_EXERCISES]) solo si la tabla está vacía.
     *
     * Se llama al arrancar. La comprobación usa [WorkoutDao.allExercises], que **sí** incluye
     * los archivados: si el usuario archivó todo su catálogo no se vuelve a sembrar.
     * Si ya hay filas, sincroniza el catálogo de fábrica de forma conservadora:
     * - solo empareja filas por nombre normalizado (trim + minúsculas),
     * - rellena la descripción únicamente si está vacía,
     * - corrige músculo principal, secundarios y categoría solo si la fila aún conserva
     *   exactamente el valor de fábrica anterior (v13),
     * - nunca toca notas, archivo, unidad preferida, id, nombre ni filas personalizadas.
     * Es idempotente: una segunda llamada sin cambios no escribe nada.
     */
    suspend fun ensureDefaultCatalog() {
        val existing = dao.allExercises()
        if (existing.isEmpty()) {
            database.withTransaction {
                DEFAULT_EXERCISES.forEach { seed -> dao.insertExercise(seed.toEntity()) }
            }
            return
        }
        syncDefaultCatalog(existing)
    }

    private suspend fun syncDefaultCatalog(existing: List<ExerciseEntity>) {
        val seedsByName = DEFAULT_EXERCISES.associateBy { normalizeExerciseName(it.name) }
        val updates = existing.mapNotNull { entity ->
            val seed = seedsByName[normalizeExerciseName(entity.name)] ?: return@mapNotNull null
            val previous = V13_CATALOG_CLASSIFICATIONS[seed.name]
                ?: CatalogClassification(seed.primary, seed.secondary, seed.category)
            var updated = entity
            if (updated.primaryMuscle == previous.primary.name) {
                updated = updated.copy(primaryMuscle = seed.primary.name)
            }
            if (updated.secondaryMuscles == MuscleGroup.toCsv(previous.secondary)) {
                updated = updated.copy(secondaryMuscles = MuscleGroup.toCsv(seed.secondary))
            }
            if (updated.category == previous.category.name) {
                updated = updated.copy(category = seed.category.name)
            }
            if (updated.description.isBlank()) {
                updated = updated.copy(description = seed.description)
            }
            updated.takeIf { it != entity }
        }
        if (updates.isEmpty()) return
        database.withTransaction { updates.forEach { dao.updateExercise(it) } }
    }

    private fun SeedExercise.toEntity() = ExerciseEntity(
        name = name,
        primaryMuscle = primary.name,
        secondaryMuscles = MuscleGroup.toCsv(secondary),
        description = description,
        category = category.name,
    )

    private fun normalizeExerciseName(value: String): String =
        value.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

    private fun normalizeDescription(value: String): String {
        val clean = value.trim()
        require(clean.length <= MAX_EXERCISE_DESCRIPTION_LENGTH) {
            "La descripción no puede superar $MAX_EXERCISE_DESCRIPTION_LENGTH caracteres."
        }
        return clean
    }

    suspend fun startSession(unit: String): Long = database.withTransaction {
        require(dao.activeSession() == null) { "Ya existe un entrenamiento activo." }
        dao.insertSession(WorkoutSessionEntity(unit = normalizedUnit(unit)))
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
        dao.updateSession(session.copy(unit = normalizedUnit(unit)))
    }

    /**
     * Añade un ejercicio a la sesión con su unidad preferida y una primera serie precargada
     * con la última sesión completada, para empezar a registrar con un solo toque.
     */
    suspend fun addExercise(sessionId: Long, exerciseId: Long, restSeconds: Int = 90): Long {
        require(restSeconds in 0..3600) { "El descanso debe estar entre 0 y 3600 segundos." }
        val session = dao.getSession(sessionId)
        require(session?.status == WorkoutSessionEntity.STATUS_ACTIVE) { "No hay un entrenamiento activo." }
        val exercise = dao.getExercise(exerciseId) ?: error("El ejercicio ya no está disponible.")
        val order = dao.nextExerciseOrder(sessionId)
        val itemId = dao.insertSessionExercise(
            WorkoutExerciseEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                orderIndex = order,
                restSeconds = restSeconds,
                unit = exercise.preferredUnit,
            )
        )
        val previous = dao.previousSets(exerciseId)
            .filter { it.isCompleted }
            .sortedBy { it.setNumber }
        val source = previous.firstOrNull { it.setNumber == 1 } ?: previous.lastOrNull()
        dao.insertSet(
            WorkoutSetEntity(
                workoutExerciseId = itemId,
                setNumber = 1,
                weightKg = source?.weightKg,
                repetitions = source?.repetitions,
                durationSeconds = source?.durationSeconds,
                rir = source?.rir,
                setType = source?.setType ?: WorkoutSetEntity.TYPE_EFFECTIVE,
                trackingType = source?.trackingType ?: WorkoutSetEntity.TYPE_REPS,
            )
        )
        return itemId
    }

    suspend fun setExerciseGroup(item: WorkoutExerciseEntity, groupId: String?) {
        dao.updateSessionExercise(item.copy(supersetGroupId = groupId?.trim()?.takeIf { it.isNotEmpty() }))
    }

    suspend fun setExerciseUnit(item: WorkoutExerciseEntity, unit: String) {
        val normalized = normalizedUnit(unit)
        database.withTransaction {
            dao.updateSessionExercise(item.copy(unit = normalized))
            dao.getExercise(item.exerciseId)?.let { exercise ->
                dao.updateExercise(exercise.copy(preferredUnit = normalized))
            }
        }
    }

    suspend fun reorderExercises(sessionId: Long, orderedIds: List<Long>) = database.withTransaction {
        val current = dao.sessionExercises(sessionId).map { it.workoutExercise }
        require(orderedIds.size == current.size && orderedIds.toSet() == current.map { it.id }.toSet()) {
            "El orden de ejercicios no es válido."
        }
        orderedIds.forEachIndexed { index, id -> dao.updateExerciseOrder(id, index) }
    }

    data class DeletedExerciseSnapshot(
        val item: WorkoutExerciseEntity,
        val sets: List<WorkoutSetEntity>,
    )

    /** Elimina un ejercicio de la sesión activa junto con sus series. Devuelve snapshot para deshacer. */
    suspend fun deleteExercise(item: WorkoutExerciseEntity): DeletedExerciseSnapshot = database.withTransaction {
        requireActiveSession(item.sessionId)
        val current = dao.sessionExercises(item.sessionId).map { it.workoutExercise }
        require(current.any { it.id == item.id }) { "El ejercicio ya no está en la sesión." }
        val sets = dao.setsForExercise(item.id)
        dao.deleteSessionExercise(item.id)
        val remaining = dao.sessionExercises(item.sessionId).map { it.workoutExercise }
        remaining.forEachIndexed { index, entry ->
            if (entry.orderIndex != index) dao.updateExerciseOrder(entry.id, index)
        }
        DeletedExerciseSnapshot(item = item, sets = sets)
    }

    /** Restaura un ejercicio eliminado (deshacer). */
    suspend fun restoreDeletedExercise(snapshot: DeletedExerciseSnapshot) = database.withTransaction {
        requireActiveSession(snapshot.item.sessionId)
        val existing = dao.sessionExercises(snapshot.item.sessionId).map { it.workoutExercise }
        val newExerciseId = dao.insertSessionExercise(
            snapshot.item.copy(id = 0, orderIndex = snapshot.item.orderIndex.coerceAtMost(existing.size))
        )
        snapshot.sets.sortedBy { it.setNumber }.forEach { set ->
            dao.insertSet(set.copy(id = 0, workoutExerciseId = newExerciseId))
        }
        val remaining = dao.sessionExercises(snapshot.item.sessionId).map { it.workoutExercise }
        remaining.forEachIndexed { index, entry ->
            if (entry.orderIndex != index) dao.updateExerciseOrder(entry.id, index)
        }
    }

    /**
     * Reemplaza el catálogo de un ejercicio (press banca → press inclinado) conservando
     * series, peso, repeticiones, RIR y estado de completado.
     */
    suspend fun replaceExercise(item: WorkoutExerciseEntity, newExerciseId: Long) {
        val current = dao.getSessionExercise(item.id) ?: error("El ejercicio ya no está en la sesión.")
        requireActiveSession(current.sessionId)
        val replacement = dao.getExercise(newExerciseId)
            ?: error("El ejercicio seleccionado ya no está disponible.")
        require(!replacement.isArchived) { "El ejercicio seleccionado está archivado." }
        dao.updateSessionExercise(current.copy(exerciseId = newExerciseId, unit = replacement.preferredUnit))
    }

    suspend fun duplicateSession(sessionId: Long, unit: String): Long = database.withTransaction {
        require(dao.activeSession() == null) { "Ya existe un entrenamiento activo." }
        dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        val newId = dao.insertSession(
            WorkoutSessionEntity(
                unit = normalizedUnit(unit),
                notes = "Copia de entrenamiento",
            )
        )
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
        fun volume(sets: List<WorkoutSetEntity>) = sets
            .filter { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE && !it.isTimed }
            .sumOf { it.volumeKg }
        val sets = items.flatMap { it.sets }.filter { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE }
        val rirValues = sets.mapNotNull { it.rir }
        val timedSeconds = sets.filter { it.isTimed }.sumOf { it.durationSeconds ?: 0 }
        val previous = dao.previousCompletedSession(sessionId)?.let { old ->
            val oldItems = dao.sessionExercises(old.id)
            volume(oldItems.flatMap { it.sets }) to oldItems.flatMap { it.sets }.count { it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE }
        }
        val records = items.sumOf { current ->
            val historicalItem = historicalExercises[current.exercise.id]
            val best = historicalItem?.let { historicalSets[it.id].orEmpty() }
                ?.filter { !it.isTimed }
                ?.maxOfOrNull { (it.weightKg ?: 0.0) * (it.repetitions ?: 0) } ?: 0.0
            current.sets.count {
                it.isCompleted && it.setType == WorkoutSetEntity.TYPE_EFFECTIVE && !it.isTimed &&
                    (it.weightKg ?: 0.0) * (it.repetitions ?: 0) > best
            }
        }
        return WorkoutSummary(
            durationMillis = ((session.endedAt ?: System.currentTimeMillis()) - session.startedAt - session.totalPausedMillis).coerceAtLeast(0),
            volumeKg = volume(items.flatMap { it.sets }),
            completedSets = sets.size,
            records = records,
            averageRir = rirValues.takeIf { it.isNotEmpty() }?.average(),
            previousVolumeKg = previous?.first,
            previousCompletedSets = previous?.second,
            totalTimedSeconds = timedSeconds,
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

    /**
     * Añade una serie precargada con la última serie registrada del ejercicio.
     * Si no hay serie previa en la sesión, usa la de la última sesión completada.
     */
    suspend fun addSet(workoutExerciseId: Long): Long {
        val item = dao.getSessionExercise(workoutExerciseId) ?: error("No se encontró el ejercicio.")
        val number = dao.nextSetNumber(workoutExerciseId)
        val current = dao.setsForExercise(workoutExerciseId).sortedBy { it.setNumber }
        val source = current.lastOrNull { it.isCompleted }
            ?: current.lastOrNull()
            ?: dao.previousSets(item.exerciseId).filter { it.isCompleted }.sortedBy { it.setNumber }.lastOrNull()
        return dao.insertSet(
            WorkoutSetEntity(
                workoutExerciseId = workoutExerciseId,
                setNumber = number,
                weightKg = source?.weightKg,
                repetitions = source?.repetitions,
                durationSeconds = source?.durationSeconds,
                rir = source?.rir,
                setType = source?.setType ?: WorkoutSetEntity.TYPE_EFFECTIVE,
                trackingType = source?.trackingType ?: WorkoutSetEntity.TYPE_REPS,
            )
        )
    }

    suspend fun saveSet(set: WorkoutSetEntity, displayWeight: Double?, unit: String) {
        require(displayWeight == null || (displayWeight.isFinite() && displayWeight >= 0.0)) {
            "El peso debe ser un número válido."
        }
        require(set.trackingType == WorkoutSetEntity.TYPE_REPS || set.trackingType == WorkoutSetEntity.TYPE_TIME) {
            "El modo de la serie no es válido."
        }
        require(set.repetitions == null || set.repetitions >= 0) { "Las repeticiones no pueden ser negativas." }
        require(set.durationSeconds == null || set.durationSeconds in 0..86_400) {
            "La duración debe estar entre 0 y 86400 segundos."
        }
        require(set.rir == null || set.rir in 0.0..10.0) { "El RIR debe estar entre 0 y 10." }
        val kg = displayWeight?.let { if (normalizedUnit(unit) == "LB") it / KG_PER_LB else it }
        dao.updateSet(set.copy(weightKg = kg))
    }

    /** Marca o desmarca una serie efectiva como llevada al fallo. */
    suspend fun setFailure(setId: Long, failure: Boolean) {
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        require(!latest.isWarmup) { "Las series de calentamiento no se marcan al fallo." }
        dao.updateSet(latest.copy(isFailure = failure))
    }

    /** Añade una bajada de peso/repeticiones a la serie (dropset). */
    suspend fun addDrop(setId: Long, displayWeight: Double, unit: String, repetitions: Int) {
        require(displayWeight.isFinite() && displayWeight >= 0.0) { "El peso del drop debe ser válido." }
        require(repetitions > 0) { "Las repeticiones del drop deben ser mayores que cero." }
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        require(!latest.isTimed) { "Los dropsets solo están disponibles en series por repeticiones." }
        val drops = latest.drops + SetDrop(
            weightKg = if (normalizedUnit(unit) == "LB") displayWeight / KG_PER_LB else displayWeight,
            repetitions = repetitions,
        )
        require(drops.size <= MAX_DROPS_PER_SET) { "Cada serie admite como máximo $MAX_DROPS_PER_SET drops." }
        dao.updateSet(latest.copy(dropsCsv = SetDrops.encode(drops)))
    }

    /** Actualiza peso/repeticiones de una bajada del dropset. */
    suspend fun updateDrop(setId: Long, index: Int, displayWeight: Double?, unit: String, repetitions: Int?) {
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        require(displayWeight == null || (displayWeight.isFinite() && displayWeight >= 0.0)) { "El peso del drop debe ser válido." }
        require(repetitions == null || repetitions >= 0) { "Las repeticiones del drop deben ser válidas." }
        val drops = latest.drops.toMutableList()
        require(index in drops.indices) { "El drop ya no existe." }
        val current = drops[index]
        val kg = displayWeight?.let { if (normalizedUnit(unit) == "LB") it / KG_PER_LB else it }
        drops[index] = current.copy(weightKg = kg ?: 0.0, repetitions = repetitions ?: 0)
        dao.updateSet(latest.copy(dropsCsv = SetDrops.encode(drops)))
    }

    /** Marca o desmarca una bajada del dropset como completada. */
    suspend fun setDropCompleted(setId: Long, index: Int, completed: Boolean, displayWeight: Double?, unit: String, repetitions: Int?) {
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        val drops = latest.drops.toMutableList()
        require(index in drops.indices) { "El drop ya no existe." }
        val current = drops[index]
        val kg = displayWeight?.let { if (normalizedUnit(unit) == "LB") it / KG_PER_LB else it }
        val nextReps = repetitions ?: current.repetitions
        val nextWeight = kg ?: current.weightKg
        if (completed) {
            require(nextReps > 0) { "Añade las repeticiones antes de completar el drop." }
        }
        drops[index] = current.copy(weightKg = nextWeight, repetitions = nextReps, isCompleted = completed)
        dao.updateSet(latest.copy(dropsCsv = SetDrops.encode(drops)))
    }

    /** Elimina una bajada concreta de la serie. */
    suspend fun removeDrop(setId: Long, index: Int) {
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        val drops = latest.drops.toMutableList()
        require(index in drops.indices) { "El drop ya no existe." }
        drops.removeAt(index)
        dao.updateSet(latest.copy(dropsCsv = SetDrops.encode(drops)))
    }

    suspend fun completeSet(setId: Long): WorkoutSessionEntity {
        val updated = database.withTransaction {
            val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
            if (latest.isTimed) {
                require((latest.durationSeconds ?: 0) > 0) { "Añade la duración antes de completar la serie." }
            } else {
                require(latest.repetitions != null) { "Añade las repeticiones antes de completar la serie." }
            }
            require(!latest.isCompleted) { "Esta serie ya está completada." }
            val now = System.currentTimeMillis()
            val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
            require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
            require(session.pausedAt == null) { "Reanuda el entrenamiento antes de completar una serie." }
            val exercise = dao.sessionExerciseForSet(setId) ?: error("No se encontró el ejercicio.")
            dao.updateSet(latest.copy(isCompleted = true, completedAt = now))
            prefillNextSet(latest)
            session.copy(
                restEndAt = if (exercise.restSeconds > 0) now + exercise.restSeconds * 1000L else null,
                restRemainingMillis = null,
            ).also { dao.updateSession(it) }
        }
        syncRestTimer(updated)
        return updated
    }

    /** Desmarca una serie completada para poder corregirla (sin borrar datos). */
    suspend fun uncompleteSet(setId: Long) {
        val latest = dao.getSet(setId) ?: error("No se encontró la serie.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        dao.updateSet(latest.copy(isCompleted = false, completedAt = null))
    }

    /** Elimina una serie concreta y renumera las restantes. Devuelve la serie eliminada para poder deshacer. */
    suspend fun deleteSet(setId: Long): WorkoutSetEntity = database.withTransaction {
        val set = dao.getSet(setId) ?: error("La serie ya no existe.")
        val session = dao.sessionForSet(setId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
        dao.deleteSet(setId)
        renumberSets(set.workoutExerciseId)
        set
    }

    /** Elimina la última serie del ejercicio. Devuelve la serie eliminada para poder deshacer. */
    suspend fun deleteLastSet(workoutExerciseId: Long): WorkoutSetEntity = database.withTransaction {
        val item = dao.getSessionExercise(workoutExerciseId) ?: error("No se encontró el ejercicio.")
        requireActiveSession(item.sessionId)
        val last = dao.setsForExercise(workoutExerciseId).maxByOrNull { it.setNumber }
            ?: error("Este ejercicio no tiene series.")
        dao.deleteSet(last.id)
        renumberSets(workoutExerciseId)
        last
    }

    /** Restaura una serie eliminada (deshacer). */
    suspend fun restoreDeletedSet(set: WorkoutSetEntity) = database.withTransaction {
        val item = dao.getSessionExercise(set.workoutExerciseId) ?: error("El ejercicio ya no existe en la sesión.")
        requireActiveSession(item.sessionId)
        dao.insertSet(set.copy(id = 0))
        renumberSets(set.workoutExerciseId)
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

    /** Descarta la sesión activa sin guardar historial, estadísticas ni PR. */
    suspend fun discardSession(sessionId: Long) {
        database.withTransaction {
            val session = dao.getSession(sessionId) ?: return@withTransaction
            require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "La sesión ya está finalizada." }
            dao.deleteSession(sessionId)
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

    private suspend fun requireActiveSession(sessionId: Long) {
        val session = dao.getSession(sessionId) ?: error("No se encontró la sesión.")
        require(session.status == WorkoutSessionEntity.STATUS_ACTIVE) { "El entrenamiento ya terminó." }
    }

    private suspend fun renumberSets(workoutExerciseId: Long) {
        dao.setsForExercise(workoutExerciseId)
            .sortedBy { it.setNumber }
            .forEachIndexed { index, set ->
                if (set.setNumber != index + 1) dao.updateSetNumber(set.id, index + 1)
            }
    }

    /** La siguiente serie pendiente sin datos hereda peso, reps y RIR de la serie completada. */
    private suspend fun prefillNextSet(completed: WorkoutSetEntity) {
        val next = dao.setsForExercise(completed.workoutExerciseId)
            .sortedBy { it.setNumber }
            .firstOrNull { !it.isCompleted && it.setNumber > completed.setNumber }
            ?: return
        if (!next.hasData) {
            dao.updateSet(
                next.copy(
                    weightKg = completed.weightKg,
                    repetitions = completed.repetitions,
                    durationSeconds = completed.durationSeconds,
                    rir = completed.rir,
                    setType = completed.setType,
                    trackingType = completed.trackingType,
                )
            )
        }
    }

    private fun normalizedUnit(unit: String): String = if (unit == "LB") "LB" else "KG"

    private companion object {
        const val KG_PER_LB = 2.2046226218
        const val MAX_DROPS_PER_SET = 10
    }
}
