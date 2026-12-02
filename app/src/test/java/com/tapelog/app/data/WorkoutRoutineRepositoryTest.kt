package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
