package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutAnalyticsCalculatorTest {

    @Test
    fun weightedSetsCountSecondaryAsHalfAndIncludeDropsVolume() {
        val rows = listOf(
            WorkoutAnalyticsSetRow(
                sessionId = 1,
                startedAt = 1_000L,
                endedAt = 2_000L,
                exerciseId = 10,
                exerciseName = "Press banca",
                primaryMuscle = "CHEST",
                setType = "EFFECTIVE",
                weightKg = 100.0,
                repetitions = 5,
                rir = 1.0,
                completedAt = 1_500L,
                secondaryMuscles = "TRICEPS,FRONT_DELTS",
                isFailure = true,
                dropsCsv = "80.0:6;60.0:8",
            )
        )
        val sessions = listOf(
            WorkoutSessionEntity(id = 1, startedAt = 1_000L, endedAt = 2_000L, status = "COMPLETED", unit = "KG")
        )

        val summary = WorkoutAnalyticsCalculator.calculate(
            rows = rows,
            sessions = sessions,
            period = WorkoutAnalyticsPeriod.ALL,
            nowMillis = 10_000L,
        )

        assertEquals(1, summary.effectiveSets)
        // volume: 100*5 + 80*6 + 60*8 = 500 + 480 + 480 = 1460
        assertEquals(1460.0, summary.volumeKg, 0.0001)

        val chest = summary.muscles.first { it.muscle == MuscleGroup.CHEST }
        val triceps = summary.muscles.first { it.muscle == MuscleGroup.TRICEPS }
        val frontDelts = summary.muscles.first { it.muscle == MuscleGroup.FRONT_DELTS }

        assertEquals(1, chest.effectiveSets)
        assertEquals(1.0, chest.weightedSets, 0.0001)
        assertEquals(0, triceps.effectiveSets)
        assertEquals(0.5, triceps.weightedSets, 0.0001)
        assertEquals(0.5, frontDelts.weightedSets, 0.0001)
    }
}
