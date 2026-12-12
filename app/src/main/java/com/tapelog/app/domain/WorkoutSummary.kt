package com.tapelog.app.domain

data class WorkoutSummary(
    val durationMillis: Long,
    val volumeKg: Double,
    val completedSets: Int,
    val records: Int,
    val averageRir: Double? = null,
    val previousVolumeKg: Double? = null,
    val previousCompletedSets: Int? = null,
    /** Tiempo total de las series efectivas registradas por duración. */
    val totalTimedSeconds: Int = 0,
) {
    val volumeDeltaPercent: Double?
        get() = previousVolumeKg?.takeIf { it > 0.0 }?.let { (volumeKg - it) / it * 100.0 }
}
