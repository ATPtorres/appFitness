package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutRoutineExerciseEntity
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.SetDrops
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineInsightsTest {

    @Test
    fun durationEstimatorUsesExecutionPlusRests() {
        val templates = listOf(
            WorkoutRoutineExerciseEntity(
                id = 1, routineId = 1, exerciseId = 1, orderIndex = 0,
                targetSets = 3, targetReps = "8", restSeconds = 90,
            ),
            WorkoutRoutineExerciseEntity(
                id = 2, routineId = 1, exerciseId = 2, orderIndex = 1,
                targetSets = 2, targetReps = "", restSeconds = 60,
                targetType = "TIME", targetDurationSeconds = 45,
            ),
        )
        // reps: 3*60 + 2*90 = 360; timed: 2*45 + 1*60 = 150; total 510s = 8.5 min
        assertEquals(510, RoutineDurationEstimator.estimateSeconds(templates))
    }

    @Test
    fun muscleVolumeWeightsPrimaryAndSecondary() {
        val templates = listOf(
            WorkoutRoutineExerciseEntity(
                id = 1, routineId = 1, exerciseId = 10, orderIndex = 0,
                targetSets = 4, targetReps = "8", restSeconds = 90,
            ),
        )
        val muscles = mapOf(10L to (MuscleGroup.CHEST to listOf(MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS)))
        val result = MuscleVolumeWeighting.routineVolume(templates, muscles)

        assertEquals(4.0, result.first { it.muscle == MuscleGroup.CHEST }.weightedSets, 0.0001)
        assertEquals(2.0, result.first { it.muscle == MuscleGroup.TRICEPS }.weightedSets, 0.0001)
        assertEquals(2.0, result.first { it.muscle == MuscleGroup.FRONT_DELTS }.weightedSets, 0.0001)
    }

    @Test
    fun dropsCsvRoundTripsAndComputesVolume() {
        val csv = "60.0:8;50.0:10"
        val drops = SetDrops.parse(csv)
        assertEquals(2, drops.size)
        assertEquals(980.0, SetDrops.totalVolumeKg(csv), 0.0001)
        assertEquals("60:8;50:10", SetDrops.encode(drops))
    }
}
