package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutTimerRepositoryTest {
    @Test
    fun completingSetStartsRestAndSessionPausePreservesItsRemainingTime() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database.workoutDao()
            val repository = WorkoutRepository(dao, database, context)
            val exerciseId = dao.insertExercise(ExerciseEntity(name = "Press banca"))
            val sessionId = repository.startSession("KG")
            val sessionExerciseId = repository.addExercise(sessionId, exerciseId, restSeconds = 60)
            val set = dao.setsForExercise(sessionExerciseId).single()
            dao.updateSet(set.copy(repetitions = 10))

            val afterSet = repository.completeSet(set.id)
            assertNotNull(afterSet.restEndAt)
            assertTrue(afterSet.restEndAt!! > System.currentTimeMillis())

            val paused = repository.pauseSession(sessionId)
            assertNotNull(paused.pausedAt)
            assertNull(paused.restEndAt)
            assertNotNull(paused.restRemainingMillis)
            assertTrue(paused.restRemainingMillis!! in 1L..60_000L)

            val resumed = repository.resumeSession(sessionId)
            assertNull(resumed.pausedAt)
            assertNull(resumed.restRemainingMillis)
            assertNotNull(resumed.restEndAt)

            val skipped = repository.skipRest(sessionId)
            assertNull(skipped.restEndAt)
            assertNull(skipped.restRemainingMillis)
        } finally {
            database.close()
        }
    }

    @Test
    fun everyRestPresetSchedulesTheExpectedRestWindow() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        listOf(30, 60, 90, 120, 180).forEach { seconds ->
            val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val dao = database.workoutDao()
                val repository = WorkoutRepository(dao, database, context)
                val exerciseId = dao.insertExercise(ExerciseEntity(name = "Ejercicio $seconds"))
                val sessionId = repository.startSession("KG")
                val itemId = repository.addExercise(sessionId, exerciseId, restSeconds = seconds)
                val set = dao.setsForExercise(itemId).single()
                repository.saveSet(set.copy(repetitions = 10), 50.0, "KG")
                val before = System.currentTimeMillis()
                val updated = repository.completeSet(set.id)
                val window = updated.restEndAt!! - before
                assertTrue(
                    "Descanso $seconds fuera de rango: $window",
                    window in (seconds * 1000L - 2_000L)..(seconds * 1000L + 2_000L),
                )
            } finally {
                database.close()
            }
        }
    }
}
