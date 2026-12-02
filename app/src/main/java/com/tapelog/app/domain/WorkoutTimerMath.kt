package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutSessionEntity

object WorkoutTimerMath {
    fun sessionElapsedMillis(session: WorkoutSessionEntity, now: Long): Long =
        ((session.pausedAt ?: now) - session.startedAt - session.totalPausedMillis).coerceAtLeast(0L)

    fun restRemainingMillis(session: WorkoutSessionEntity, now: Long): Long =
        when {
            session.restEndAt != null -> (session.restEndAt - now).coerceAtLeast(0L)
            session.restRemainingMillis != null -> session.restRemainingMillis.coerceAtLeast(0L)
            else -> 0L
        }
}
