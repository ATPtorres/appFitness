package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.model.MuscleGroup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pruebas de las acciones nuevas del módulo de entrenamiento. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutOverhaulRepositoryTest {

    private fun withRepository(block: suspend (WorkoutRepository, TapelogDatabase) -> Unit) = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            block(WorkoutRepository(database.workoutDao(), database, context), database)
        } finally {
            database.close()
        }
    }

    @Test
    fun deletingExerciseRemovesItsSetsAndRenumbersRemainingItems() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val benchId = dao.insertExercise(ExerciseEntity(name = "Press banca"))
        val rowId = dao.insertExercise(ExerciseEntity(name = "Remo"))
        val sessionId = repository.startSession("KG")
        val benchItem = repository.addExercise(sessionId, benchId).let { id ->
            dao.getSessionExercise(id)!!
        }
        val rowItemId = repository.addExercise(sessionId, rowId)
        dao.insertSet(WorkoutSetEntity(workoutExerciseId = benchItem.id, setNumber = 2, repetitions = 8))
        dao.insertSet(WorkoutSetEntity(workoutExerciseId = rowItemId, setNumber = 1, repetitions = 10))

        repository.deleteExercise(benchItem)

        val remaining = dao.sessionExercises(sessionId)
        assertEquals(1, remaining.size)
        assertEquals("Remo", remaining.single().exercise.name)
        assertEquals(0, remaining.single().workoutExercise.orderIndex)
        assertEquals(2, dao.allSets().size)
        assertTrue(dao.allSets().all { it.workoutExerciseId == rowItemId })
    }

    @Test
    fun deletingSpecificSetRenumbersTheRest() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val exerciseId = dao.insertExercise(ExerciseEntity(name = "Sentadilla"))
        val sessionId = repository.startSession("KG")
        val itemId = repository.addExercise(sessionId, exerciseId)
        repository.addSet(itemId)
        repository.addSet(itemId)
        val before = dao.setsForExercise(itemId)
        assertEquals(listOf(1, 2, 3), before.map { it.setNumber })

        repository.deleteSet(before[1].id)

        val after = dao.setsForExercise(itemId)
        assertEquals(listOf(1, 2), after.map { it.setNumber })
        assertEquals(setOf(before[0].id, before[2].id), after.map { it.id }.toSet())
    }

    @Test
    fun replacingExerciseKeepsSetsWeightRepsRirAndCompletion() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val benchId = dao.insertExercise(ExerciseEntity(name = "Press banca"))
        val inclineId = dao.insertExercise(ExerciseEntity(name = "Press inclinado", preferredUnit = "LB"))
        val sessionId = repository.startSession("KG")
        val itemId = repository.addExercise(sessionId, benchId)
        val item = dao.getSessionExercise(itemId)!!
        val set = dao.setsForExercise(itemId).single()
        repository.saveSet(set.copy(repetitions = 8, rir = 2.0), 80.0, "KG")
        repository.completeSet(set.id)

        repository.replaceExercise(item, inclineId)

        val replaced = dao.getSessionExercise(itemId)!!
        assertEquals(inclineId, replaced.exerciseId)
        assertEquals("LB", replaced.unit)
        val preserved = dao.setsForExercise(itemId).single()
        assertEquals(80.0, preserved.weightKg!!, 0.0001)
        assertEquals(8, preserved.repetitions)
        assertEquals(2.0, preserved.rir!!, 0.0001)
        assertTrue(preserved.isCompleted)
    }

    @Test
    fun perExerciseUnitIsPersistedWithoutChangingOtherExercises() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val benchId = repository.createExercise("Press banca", MuscleGroup.CHEST, preferredUnit = "KG")
        val rowId = repository.createExercise("Remo", MuscleGroup.UPPER_BACK, preferredUnit = "LB")
        val sessionId = repository.startSession("KG")
        val benchItem = repository.addExercise(sessionId, benchId).let { dao.getSessionExercise(it)!! }
        val rowItem = repository.addExercise(sessionId, rowId).let { dao.getSessionExercise(it)!! }

        assertEquals("KG", benchItem.unit)
        assertEquals("LB", rowItem.unit)

        repository.setExerciseUnit(benchItem, "LB")

        assertEquals("LB", dao.getSessionExercise(benchItem.id)!!.unit)
        assertEquals("LB", dao.getExercise(benchId)!!.preferredUnit)
        assertEquals("LB", dao.getSessionExercise(rowItem.id)!!.unit)
        assertEquals("LB", dao.getExercise(rowId)!!.preferredUnit)
        assertEquals("KG", dao.getSession(sessionId)!!.unit)
    }

    @Test
    fun discardingActiveSessionLeavesNoHistoryStatisticsOrSets() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val exerciseId = dao.insertExercise(ExerciseEntity(name = "Peso muerto"))
        val sessionId = repository.startSession("KG")
        val itemId = repository.addExercise(sessionId, exerciseId)
        val set = dao.setsForExercise(itemId).single()
        repository.saveSet(set.copy(repetitions = 5), 120.0, "KG")
        repository.completeSet(set.id)

        repository.discardSession(sessionId)

        assertNull(repository.activeSession())
        assertTrue(dao.allSessions().isEmpty())
        assertTrue(dao.allSessionExercises().isEmpty())
        assertTrue(dao.allSets().isEmpty())
        assertFalse(dao.allSessions().any { it.status == WorkoutSessionEntity.STATUS_COMPLETED })
    }

    @Test
    fun dragAndDropOrderIsPersisted() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val ids = listOf("A", "B", "C").map { dao.insertExercise(ExerciseEntity(name = it)) }
        val sessionId = repository.startSession("KG")
        val itemIds = ids.map { repository.addExercise(sessionId, it) }

        repository.reorderExercises(sessionId, itemIds.reversed())

        val persisted = dao.sessionExercises(sessionId)
        assertEquals(itemIds.reversed(), persisted.map { it.workoutExercise.id })
        assertEquals(listOf(0, 1, 2), persisted.map { it.workoutExercise.orderIndex })
    }

    @Test
    fun completingSetPrefillsNextSetAndAddSetCopiesTheLastCompletedOne() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val exerciseId = dao.insertExercise(ExerciseEntity(name = "Press militar"))
        val sessionId = repository.startSession("KG")
        val itemId = repository.addExercise(sessionId, exerciseId)
        val first = dao.setsForExercise(itemId).single()
        repository.saveSet(first.copy(repetitions = 10, rir = 1.0), 40.0, "KG")
        repository.completeSet(first.id)

        val next = repository.addSet(itemId)

        val loaded = dao.getSet(next)!!
        assertEquals(40.0, loaded.weightKg!!, 0.0001)
        assertEquals(10, loaded.repetitions)
        assertEquals(1.0, loaded.rir!!, 0.0001)
        assertFalse(loaded.isCompleted)
        assertEquals(2, loaded.setNumber)
    }

    @Test
    fun timedSetCompletesWithoutRepsAndDoesNotAddVolume() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val exerciseId = dao.insertExercise(ExerciseEntity(name = "Plancha"))
        val sessionId = repository.startSession("KG")
        val itemId = repository.addExercise(sessionId, exerciseId)
        val set = dao.setsForExercise(itemId).single()

        repository.saveSet(
            set.copy(durationSeconds = 45, trackingType = WorkoutSetEntity.TYPE_TIME),
            displayWeight = null,
            unit = "KG",
        )
        repository.completeSet(set.id)

        val completed = dao.getSet(set.id)!!
        assertEquals(WorkoutSetEntity.TYPE_TIME, completed.trackingType)
        assertEquals(45, completed.durationSeconds)
        assertNull(completed.repetitions)
        assertEquals(0.0, completed.volumeKg, 0.0001)
        assertEquals(45, repository.summaryForSession(sessionId).totalTimedSeconds)
        assertEquals(0.0, repository.summaryForSession(sessionId).volumeKg, 0.0001)
    }

    @Test
    fun addingSetCopiesTrackingModeAndDurationFromTimedSet() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val exerciseId = dao.insertExercise(ExerciseEntity(name = "Isométrico"))
        val sessionId = repository.startSession("KG")
        val itemId = repository.addExercise(sessionId, exerciseId)
        val first = dao.setsForExercise(itemId).single()
        repository.saveSet(
            first.copy(durationSeconds = 30, trackingType = WorkoutSetEntity.TYPE_TIME),
            displayWeight = 12.5,
            unit = "KG",
        )
        repository.completeSet(first.id)

        val next = dao.getSet(repository.addSet(itemId))!!

        assertEquals(WorkoutSetEntity.TYPE_TIME, next.trackingType)
        assertEquals(30, next.durationSeconds)
        assertEquals(12.5, next.weightKg!!, 0.0001)
        assertFalse(next.isCompleted)
    }

    @Test
    fun savingWeightInPoundsStoresKilograms() = withRepository { repository, database ->
        val dao = database.workoutDao()
        val exerciseId = dao.insertExercise(ExerciseEntity(name = "Curl"))
        val sessionId = repository.startSession("LB")
        val itemId = repository.addExercise(sessionId, exerciseId)
        val set = dao.setsForExercise(itemId).single()

        repository.saveSet(set.copy(repetitions = 12), 100.0, "LB")

        val stored = dao.getSet(set.id)!!
        assertEquals(45.3592, stored.weightKg!!, 0.0001)
    }
}
