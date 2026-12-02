package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutTimerMathTest {
    @Test
    fun runningSessionExcludesAccumulatedPauses() {
        val session = WorkoutSessionEntity(
            startedAt = 1_000L,
            totalPausedMillis = 2_000L,
        )
        assertEquals(7_000L, WorkoutTimerMath.sessionElapsedMillis(session, 10_000L))
    }

    @Test
    fun pausedSessionDoesNotAdvance() {
        val session = WorkoutSessionEntity(
            startedAt = 1_000L,
            pausedAt = 8_000L,
            totalPausedMillis = 2_000L,
        )
        assertEquals(5_000L, WorkoutTimerMath.sessionElapsedMillis(session, 50_000L))
    }

    @Test
    fun restCountdownUsesDeadlineOrPersistedRemainingTime() {
        val running = WorkoutSessionEntity(restEndAt = 15_000L)
        val paused = WorkoutSessionEntity(restRemainingMillis = 4_000L)
        assertEquals(5_000L, WorkoutTimerMath.restRemainingMillis(running, 10_000L))
        assertEquals(4_000L, WorkoutTimerMath.restRemainingMillis(paused, 99_000L))
    }
}
