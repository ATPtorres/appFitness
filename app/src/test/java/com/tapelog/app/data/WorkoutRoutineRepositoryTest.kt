package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.data.local.WorkoutSetEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutRoutineRepositoryTest {
    @Test
    fun routineCanBeDuplicatedAndStartedWithoutChangingTemplate() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val workoutDao = database.workoutDao()
            val routineDao = database.workoutRoutineDao()
            val repository = WorkoutRoutineRepository(routineDao, workoutDao, database)
            val benchId = workoutDao.insertExercise(ExerciseEntity(name = "Press banca"))
            val rowId = workoutDao.insertExercise(ExerciseEntity(name = "Remo"))
            val routineId = repository.createRoutine("Torso")
            repository.addExercise(routineId, benchId, sets = 4, reps = "6-8", weightKg = 60.0, restSeconds = 120)
            repository.addExercise(routineId, rowId, sets = 3, reps = "10", restSeconds = 90)
            val templateItems = routineDao.exercisesForRoutine(routineId)
            repository.toggleSuperset(routineId, templateItems.first().id)

            val duplicateId = repository.duplicateRoutine(routineId)
            assertEquals(2, routineDao.exercisesForRoutine(duplicateId).size)

            val sessionId = repository.startRoutine(routineId, "KG")
            val sessionItems = workoutDao.sessionExercises(sessionId)
            assertEquals(2, sessionItems.size)
            assertEquals(4, sessionItems.first().sets.size)
            assertEquals(60.0, sessionItems.first().sets.first().weightKg!!, 0.0001)
            assertNotNull(sessionItems.first().workoutExercise.supersetGroupId)
            assertEquals(2, routineDao.exercisesForRoutine(routineId).size)
        } finally {
            database.close()
        }
    }

    @Test
    fun timedRoutineTargetSeedsTimedSets() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val workoutDao = database.workoutDao()
            val routineDao = database.workoutRoutineDao()
            val repository = WorkoutRoutineRepository(routineDao, workoutDao, database)
            val plankId = workoutDao.insertExercise(ExerciseEntity(name = "Plancha"))
            val routineId = repository.createRoutine("Core")
            repository.addExercise(
                routineId,
                plankId,
                sets = 3,
                targetType = WorkoutSetEntity.TYPE_TIME,
                targetDurationSeconds = 60,
            )

            val template = routineDao.exercisesForRoutine(routineId).single()
            assertEquals(WorkoutSetEntity.TYPE_TIME, template.targetType)
            assertEquals(60, template.targetDurationSeconds)
            assertEquals("", template.targetReps)

            val sessionId = repository.startRoutine(routineId, "KG")
            val sets = workoutDao.sessionExercises(sessionId).single().sets
            assertEquals(3, sets.size)
            assertEquals(true, sets.all { it.trackingType == WorkoutSetEntity.TYPE_TIME && it.durationSeconds == 60 })
        } finally {
            database.close()
        }
    }

    @Test
    fun routineExerciseConfigCanBeUpdated() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val workoutDao = database.workoutDao()
            val routineDao = database.workoutRoutineDao()
            val repository = WorkoutRoutineRepository(routineDao, workoutDao, database)
            val benchId = workoutDao.insertExercise(ExerciseEntity(name = "Press banca"))
            val routineId = repository.createRoutine("Fuerza")
            repository.addExercise(routineId, benchId, sets = 3, reps = "8-12", weightKg = 50.0, restSeconds = 90)
            val template = routineDao.exercisesForRoutine(routineId).single()

            repository.updateRoutineExercise(
                template,
                sets = 5,
                reps = "5",
                weightKg = 70.0,
                restSeconds = 180,
            )

            val updated = routineDao.exercisesForRoutine(routineId).single()
            assertEquals(5, updated.targetSets)
            assertEquals("5", updated.targetReps)
            assertEquals(70.0, updated.suggestedWeightKg!!, 0.0001)
            assertEquals(180, updated.restSeconds)

            val sessionId = repository.startRoutine(routineId, "KG")
            val sets = workoutDao.sessionExercises(sessionId).single().sets
            assertEquals(5, sets.size)
            assertEquals(70.0, sets.first().weightKg!!, 0.0001)

            val invalid = runCatching {
                repository.updateRoutineExercise(updated, sets = 0, reps = "5", weightKg = null, restSeconds = 60)
            }
            assertTrue(invalid.isFailure)
        } finally {
            database.close()
        }
    }

    @Test
    fun routineExercisesCanBeReordered() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val workoutDao = database.workoutDao()
            val routineDao = database.workoutRoutineDao()
            val repository = WorkoutRoutineRepository(routineDao, workoutDao, database)
            val benchId = workoutDao.insertExercise(ExerciseEntity(name = "Press banca"))
            val pullId = workoutDao.insertExercise(ExerciseEntity(name = "Dominadas pronas"))
            val squatId = workoutDao.insertExercise(ExerciseEntity(name = "Sentadilla"))
            val routineId = repository.createRoutine("Full body")
            repository.addExercise(routineId, benchId, sets = 3, reps = "8")
            repository.addExercise(routineId, pullId, sets = 3, reps = "8")
            repository.addExercise(routineId, squatId, sets = 3, reps = "8")

            val original = routineDao.exercisesForRoutine(routineId).sortedBy { it.orderIndex }
            assertEquals(listOf(benchId, pullId, squatId), original.map { it.exerciseId })

            // Las dominadas pasan a ir primero, como al arrastrarlas en el diálogo.
            repository.reorder(routineId, listOf(original[1].id, original[0].id, original[2].id))

            val reordered = routineDao.exercisesForRoutine(routineId).sortedBy { it.orderIndex }
            assertEquals(listOf(pullId, benchId, squatId), reordered.map { it.exerciseId })

            // Al iniciar la rutina, la sesión respeta el nuevo orden.
            val sessionId = repository.startRoutine(routineId, "KG")
            assertEquals(
                listOf(pullId, benchId, squatId),
                workoutDao.sessionExercises(sessionId).map { it.workoutExercise.exerciseId },
            )

            // Una lista que no es permutación completa de los ejercicios se rechaza.
            val invalid = runCatching { repository.reorder(routineId, listOf(original[0].id)) }
            assertTrue(invalid.isFailure)
        } finally {
            database.close()
        }
    }
}
