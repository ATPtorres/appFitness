package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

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

    @Test
    fun weeklyMuscleSetsCountFractionalSetsAndDistinctSessionsPerWeek() {
        val zone = ZoneOffset.UTC
        // 2026-01-05 es un lunes: la semana natural arranca ese día.
        val weekStart = LocalDate.of(2026, 1, 5).atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMillis = weekStart + 12 * 3_600_000L

        // Press banca: 3 series completadas en una única sesión.
        val rows = (0 until 3).map { index ->
            val completedAt = weekStart + index * 1_800_000L + 60_000L
            WorkoutAnalyticsSetRow(
                sessionId = 7,
                startedAt = completedAt - 60_000L,
                endedAt = completedAt,
                exerciseId = 10,
                exerciseName = "Press banca",
                primaryMuscle = "CHEST",
                setType = "EFFECTIVE",
                weightKg = 45.0,
                repetitions = 10,
                rir = 2.0,
                completedAt = completedAt,
                secondaryMuscles = "TRICEPS,FRONT_DELTS",
            )
        }
        val sessions = listOf(
            WorkoutSessionEntity(id = 7, startedAt = weekStart, endedAt = nowMillis, status = "COMPLETED", unit = "KG"),
        )

        val summary = WorkoutAnalyticsCalculator.calculate(
            rows = rows,
            sessions = sessions,
            period = WorkoutAnalyticsPeriod.DAYS_7,
            nowMillis = nowMillis,
            zoneId = zone,
        )

        val chest = summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.CHEST }
        val triceps = summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.TRICEPS }
        val frontDelts = summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.FRONT_DELTS }

        // Series ponderadas: principal 1.0, secundarios 0.5.
        assertEquals(3.0, chest.weightedSets, 0.0001)
        assertEquals(1.5, triceps.weightedSets, 0.0001)
        assertEquals(1.5, frontDelts.weightedSets, 0.0001)

        // Frecuencia: las tres series ocurrieron en la misma sesión.
        assertEquals(1, chest.sessions)
        assertEquals(1, triceps.sessions)
        assertEquals(1, frontDelts.sessions)
    }

    @Test
    fun weeklyMuscleSessionsAreCountedPerDistinctSession() {
        val zone = ZoneOffset.UTC
        val weekStart = LocalDate.of(2026, 1, 5).atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMillis = weekStart + 4 * 86_400_000L

        // Dos sesiones distintas de la misma semana: lunes y miércoles.
        val rows = listOf(0L, 2L).map { dayOffset ->
            val completedAt = weekStart + dayOffset * 86_400_000L + 3_600_000L
            WorkoutAnalyticsSetRow(
                sessionId = dayOffset + 1,
                startedAt = completedAt - 60_000L,
                endedAt = completedAt,
                exerciseId = 11,
                exerciseName = "Press banca",
                primaryMuscle = "CHEST",
                setType = "EFFECTIVE",
                weightKg = 45.0,
                repetitions = 10,
                rir = 2.0,
                completedAt = completedAt,
                secondaryMuscles = "TRICEPS",
            )
        }

        val summary = WorkoutAnalyticsCalculator.calculate(
            rows = rows,
            sessions = emptyList(),
            period = WorkoutAnalyticsPeriod.DAYS_7,
            nowMillis = nowMillis,
            zoneId = zone,
        )

        assertEquals(2, summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.CHEST }.sessions)
        assertEquals(2, summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.TRICEPS }.sessions)
        assertEquals(2.0, summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.CHEST }.weightedSets, 0.0001)
        assertEquals(1.0, summary.weeklyMuscleSets.first { it.muscle == MuscleGroup.TRICEPS }.weightedSets, 0.0001)
    }
}
