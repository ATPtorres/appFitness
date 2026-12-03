package com.tapelog.app.domain

/**
 * Planificación del aviso de fin de descanso. El aviso se repite unas pocas veces para que
 * el usuario lo detecte aunque no esté mirando el teléfono, sin convertirse en una alarma infinita.
 */
object WorkoutRestAlerts {
    const val BURST_COUNT = 3
    const val INTERVAL_MILLIS = 15_000L

    fun alertTimes(endAt: Long): List<Long> = List(BURST_COUNT) { index ->
        endAt + index * INTERVAL_MILLIS
    }

    fun isDue(endAt: Long, index: Int, now: Long): Boolean =
        index in 0 until BURST_COUNT && now >= endAt + index * INTERVAL_MILLIS
}
