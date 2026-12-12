package com.tapelog.app.data.local

/** Completed effective set joined with its session and primary-muscle exercise metadata. */
data class WorkoutAnalyticsSetRow(
    val sessionId: Long,
    val startedAt: Long,
    val endedAt: Long?,
    val exerciseId: Long,
    val exerciseName: String,
    val primaryMuscle: String?,
    val setType: String,
    val weightKg: Double?,
    val repetitions: Int?,
    val rir: Double?,
    val completedAt: Long?,
    val secondaryMuscles: String? = null,
    val isFailure: Boolean = false,
    val dropsCsv: String? = null,
)
