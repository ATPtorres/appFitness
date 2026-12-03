package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.domain.model.MuscleGroup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La sesión activa, sus unidades y el descanso sobreviven a cerrar y reabrir la base. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutStatePersistenceTest {

    @Test
    fun activeSessionSurvivesDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val first = Room.databaseBuilder(context, TapelogDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
        val sessionId: Long
        val itemId: Long
        val restEndAt: Long?
        try {
            val repository = WorkoutRepository(first.workoutDao(), first, context)
            val exerciseId = repository.createExercise("Press banca", MuscleGroup.CHEST, preferredUnit = "LB")
            sessionId = repository.startSession("KG")
            itemId = repository.addExercise(sessionId, exerciseId)
            val set = first.workoutDao().setsForExercise(itemId).single()
            repository.saveSet(set.copy(repetitions = 8, rir = 1.0), 60.0, "LB")
            repository.completeSet(set.id)
            restEndAt = first.workoutDao().getSession(sessionId)!!.restEndAt
            assertNotNull(restEndAt)
        } finally {
            first.close()
        }

        val second = Room.databaseBuilder(context, TapelogDatabase::class.java, DB_NAME)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = WorkoutRepository(second.workoutDao(), second, context)
            val active = repository.activeSession()
            assertEquals(sessionId, active!!.id)
            assertEquals(restEndAt, active.restEndAt)

            val item = second.workoutDao().sessionExercises(sessionId).single()
            assertEquals(itemId, item.workoutExercise.id)
            assertEquals("LB", item.workoutExercise.unit)
            assertEquals("LB", item.exercise.preferredUnit)

            val set = item.sets.single()
            assertTrue(set.isCompleted)
            assertEquals(8, set.repetitions)
            assertEquals(1.0, set.rir!!, 0.0001)
            assertEquals(60.0 / 2.2046226218, set.weightKg!!, 0.0001)
        } finally {
            second.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private companion object {
        const val DB_NAME = "workout_state_persistence_test.db"
    }
}
