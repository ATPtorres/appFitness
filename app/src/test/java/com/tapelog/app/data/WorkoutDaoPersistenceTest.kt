package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.data.local.WorkoutExerciseEntity
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.data.local.WorkoutSetEntity
import com.tapelog.app.domain.model.MuscleGroup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutDaoPersistenceTest {
    @Test
    fun sessionExercisesAndSetsArePersisted() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database.workoutDao()
            val exerciseId = dao.insertExercise(ExerciseEntity(name = "Press banca", primaryMuscle = MuscleGroup.CHEST.name))
            val sessionId = dao.insertSession(WorkoutSessionEntity(unit = "KG"))
            val itemId = dao.insertSessionExercise(
                WorkoutExerciseEntity(sessionId = sessionId, exerciseId = exerciseId, orderIndex = 0)
            )
            dao.insertSet(
                WorkoutSetEntity(
                    workoutExerciseId = itemId,
                    setNumber = 1,
                    weightKg = 60.0,
                    repetitions = 10,
                    rpe = 8.0,
                    isCompleted = true,
                    completedAt = 200L,
                )
            )

            val items = dao.sessionExercises(sessionId)
            assertEquals(1, items.size)
            assertEquals("Press banca", items.single().exercise.name)
            assertEquals(MuscleGroup.CHEST, items.single().exercise.muscleGroup)
            assertEquals(60.0, items.single().sets.single().weightKg!!, 0.0001)
            assertEquals(8.0, items.single().sets.single().rpe!!, 0.0001)
        } finally {
            database.close()
        }
    }

    @Test
    fun previousSetsComeFromMostRecentCompletedSession() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database.workoutDao()
            val exerciseId = dao.insertExercise(ExerciseEntity(name = "Sentadilla"))
            val oldSessionId = dao.insertSession(
                WorkoutSessionEntity(startedAt = 100L, endedAt = 200L, status = "COMPLETED")
            )
            val oldItemId = dao.insertSessionExercise(
                WorkoutExerciseEntity(sessionId = oldSessionId, exerciseId = exerciseId, orderIndex = 0)
            )
            dao.insertSet(WorkoutSetEntity(workoutExerciseId = oldItemId, setNumber = 1, weightKg = 80.0, repetitions = 8, isCompleted = true))

            val newerSessionId = dao.insertSession(
                WorkoutSessionEntity(startedAt = 300L, endedAt = 400L, status = "COMPLETED")
            )
            val newerItemId = dao.insertSessionExercise(
                WorkoutExerciseEntity(sessionId = newerSessionId, exerciseId = exerciseId, orderIndex = 0)
            )
            dao.insertSet(WorkoutSetEntity(workoutExerciseId = newerItemId, setNumber = 1, weightKg = 85.0, repetitions = 6, isCompleted = true))

            val previous = dao.previousSets(exerciseId)
            assertEquals(1, previous.size)
            assertEquals(85.0, previous.single().weightKg!!, 0.0001)
        } finally {
            database.close()
        }
    }
}
