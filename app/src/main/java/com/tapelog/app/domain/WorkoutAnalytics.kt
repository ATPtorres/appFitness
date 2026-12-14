package com.tapelog.app.domain

import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import com.tapelog.app.domain.model.MuscleGroup
import com.tapelog.app.domain.model.SetDrops
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class WorkoutAnalyticsPeriod(val label: String, val days: Int?) {
    DAYS_7("7 días", 7),
    DAYS_30("30 días", 30),
    DAYS_90("90 días", 90),
    ALL("Todo", null),
}

data class MuscleAnalytics(
    val muscle: MuscleGroup,
    /** Series en las que este músculo es el principal (sin ponderar). */
    val effectiveSets: Int,
    /** Series ponderadas: principal 1.0 y cada secundario 0.5 por defecto. */
    val weightedSets: Double,
    val volumeKg: Double,
    val sessions: Int,
)

/** Series efectivas de la semana natural actual (lunes a domingo) por grupo muscular. */
data class WeeklyMuscleSets(
    val muscle: MuscleGroup,
    val effectiveSets: Int,
    val weightedSets: Double,
    val volumeKg: Double,
    /** Sesiones distintas de la semana en las que este grupo muscular fue principal o secundario. */
    val sessions: Int,
)

data class WeeklyWorkoutTrend(
    val weekStartMillis: Long,
    val label: String,
    val effectiveSets: Int,
    val volumeKg: Double,
)

data class ExerciseStrengthBest(
    val exerciseName: String,
    val estimatedOneRmKg: Double,
    val weightKg: Double,
    val repetitions: Int,
)

data class WorkoutAnalyticsSummary(
    val sessions: Int = 0,
    val effectiveSets: Int = 0,
    val volumeKg: Double = 0.0,
    val averageDurationMinutes: Double? = null,
    /** RIR medio de las series efectivas con RIR registrado. */
    val averageRir: Double? = null,
    val muscles: List<MuscleAnalytics> = emptyList(),
    val weeklyTrend: List<WeeklyWorkoutTrend> = emptyList(),
    val weeklyMuscleSets: List<WeeklyMuscleSets> = emptyList(),
    val strengthBests: List<ExerciseStrengthBest> = emptyList(),
    val hasData: Boolean = false,
)

object WorkoutAnalyticsCalculator {
    private const val DAY_MILLIS = 86_400_000L

    fun calculate(
        rows: List<WorkoutAnalyticsSetRow>,
        sessions: List<WorkoutSessionEntity>,
        period: WorkoutAnalyticsPeriod,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        primaryMuscleWeight: Double = MuscleVolumeWeighting.DEFAULT_PRIMARY_WEIGHT,
        secondaryMuscleWeight: Double = MuscleVolumeWeighting.DEFAULT_SECONDARY_WEIGHT,
    ): WorkoutAnalyticsSummary {
        val cutoff = period.days?.let { nowMillis - it * DAY_MILLIS }
        fun timestamp(row: WorkoutAnalyticsSetRow): Long =
            row.completedAt ?: row.endedAt ?: row.startedAt

        val selectedRows = rows.filter { row ->
            (cutoff == null || timestamp(row) >= cutoff) && row.setType == "EFFECTIVE"
        }
        val completedSessions = sessions.filter {
            it.status == WorkoutSessionEntity.STATUS_COMPLETED &&
                (cutoff == null || (it.endedAt ?: it.startedAt) >= cutoff)
        }
        fun volume(row: WorkoutAnalyticsSetRow): Double {
            val weight = row.weightKg
            val reps = row.repetitions
            val base = if (weight != null && reps != null && weight.isFinite() && weight >= 0.0 && reps > 0) {
                weight * reps
            } else {
                0.0
            }
            return base + SetDrops.totalVolumeKg(row.dropsCsv)
        }

        val durations = completedSessions.mapNotNull { session ->
            session.endedAt?.let { end ->
                (end - session.startedAt - session.totalPausedMillis).coerceAtLeast(0L) / 60_000.0
            }
        }

        val muscles = muscleBreakdown(
            rows = selectedRows,
            primaryMuscleWeight = primaryMuscleWeight,
            secondaryMuscleWeight = secondaryMuscleWeight,
            volume = ::volume,
        ).map { entry ->
            MuscleAnalytics(
                muscle = entry.muscle,
                effectiveSets = entry.primarySets,
                weightedSets = entry.weightedSets,
                volumeKg = entry.volumeKg,
                sessions = entry.sessions,
            )
        }

        val weekly = selectedRows
            .groupBy { row ->
                Instant.ofEpochMilli(timestamp(row))
                    .atZone(zoneId).toLocalDate()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }
            .toSortedMap()
        val trend = weekly.map { (week, list) ->
            WeeklyWorkoutTrend(
                weekStartMillis = week.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                label = "%02d/%02d".format(Locale.getDefault(), week.dayOfMonth, week.monthValue),
                effectiveSets = list.size,
                volumeKg = list.sumOf(::volume),
            )
        }.takeLast(8)

        val currentWeekStart = Instant.ofEpochMilli(nowMillis)
            .atZone(zoneId).toLocalDate()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay(zoneId).toInstant().toEpochMilli()
        val weeklyRows = selectedRows.filter { row ->
            val at = timestamp(row)
            at >= currentWeekStart && at <= nowMillis
        }
        val weeklyMuscleSets = muscleBreakdown(
            rows = weeklyRows,
            primaryMuscleWeight = primaryMuscleWeight,
            secondaryMuscleWeight = secondaryMuscleWeight,
            volume = ::volume,
        ).map { entry ->
            WeeklyMuscleSets(
                muscle = entry.muscle,
                effectiveSets = entry.primarySets,
                weightedSets = entry.weightedSets,
                volumeKg = entry.volumeKg,
                sessions = entry.sessions,
            )
        }

        val bests = selectedRows.mapNotNull { row ->
            val weight = row.weightKg
            val reps = row.repetitions
            if (weight == null || reps == null || !weight.isFinite() || weight <= 0.0 || reps !in 1..30) {
                null
            } else {
                ExerciseStrengthBest(row.exerciseName, weight * (1.0 + reps / 30.0), weight, reps)
            }
        }.groupBy { it.exerciseName }
            .mapNotNull { (_, attempts) -> attempts.maxByOrNull { it.estimatedOneRmKg } }
            .sortedByDescending { it.estimatedOneRmKg }
            .take(8)

        val rirValues = selectedRows.mapNotNull { it.rir }
        return WorkoutAnalyticsSummary(
            sessions = completedSessions.size,
            effectiveSets = selectedRows.size,
            volumeKg = selectedRows.sumOf(::volume),
            averageDurationMinutes = durations.takeIf { it.isNotEmpty() }?.average(),
            averageRir = rirValues.takeIf { it.isNotEmpty() }?.average(),
            muscles = muscles,
            weeklyTrend = trend,
            weeklyMuscleSets = weeklyMuscleSets,
            strengthBests = bests,
            hasData = selectedRows.isNotEmpty() || completedSessions.isNotEmpty(),
        )
    }

    private data class MuscleBreakdown(
        val muscle: MuscleGroup,
        val primarySets: Int,
        val weightedSets: Double,
        val volumeKg: Double,
        val sessions: Int,
    )

    private fun muscleBreakdown(
        rows: List<WorkoutAnalyticsSetRow>,
        primaryMuscleWeight: Double,
        secondaryMuscleWeight: Double,
        volume: (WorkoutAnalyticsSetRow) -> Double,
    ): List<MuscleBreakdown> {
        val primaryGroups = rows.groupBy { MuscleGroup.fromLegacy(it.primaryMuscle) }
        val rowsByMuscle = mutableMapOf<MuscleGroup, MutableList<WorkoutAnalyticsSetRow>>()
        val weighted = mutableMapOf<MuscleGroup, Double>()

        rows.forEach { row ->
            val primary = MuscleGroup.fromLegacy(row.primaryMuscle)
            val secondary = MuscleGroup.fromCsv(row.secondaryMuscles).filter { it != primary }
            rowsByMuscle.getOrPut(primary) { mutableListOf() }.add(row)
            secondary.forEach { muscle ->
                rowsByMuscle.getOrPut(muscle) { mutableListOf() }.add(row)
            }
            MuscleVolumeWeighting.contribute(
                target = weighted,
                primary = primary,
                secondary = secondary,
                sets = 1.0,
                primaryWeight = primaryMuscleWeight,
                secondaryWeight = secondaryMuscleWeight,
            )
        }

        return rowsByMuscle.map { (muscle, list) ->
            MuscleBreakdown(
                muscle = muscle,
                primarySets = primaryGroups[muscle]?.size ?: 0,
                weightedSets = weighted[muscle] ?: 0.0,
                volumeKg = list.sumOf(volume),
                sessions = list.map { it.sessionId }.distinct().size,
            )
        }.sortedWith(
            compareByDescending<MuscleBreakdown> { it.weightedSets }
                .thenBy { it.muscle.displayName.lowercase(Locale.ROOT) }
        )
    }
}

data class TrainingCalendarDay(
    val dateEpochDay: Long,
    val sessions: Int,
)

data class TrainingCalendarSummary(
    val trainedDaysLast30: Int = 0,
    val sessionsLast7Days: Int = 0,
    val currentWeekSessions: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val recentDays: List<TrainingCalendarDay> = emptyList(), // last 28 days
)

object TrainingCalendarCalculator {
    fun calculate(
        sessions: List<com.tapelog.app.data.local.WorkoutSessionEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    ): TrainingCalendarSummary {
        val completed = sessions.filter { it.status == com.tapelog.app.data.local.WorkoutSessionEntity.STATUS_COMPLETED }
        val byDay = completed.groupBy {
            java.time.Instant.ofEpochMilli(it.endedAt ?: it.startedAt).atZone(zoneId).toLocalDate()
        }.mapValues { it.value.size }

        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val last30Start = today.minusDays(29)
        val last7Start = today.minusDays(6)
        val weekStart = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))

        val trainedDaysLast30 = (0L..29L).count { byDay.containsKey(last30Start.plusDays(it)) }
        val sessionsLast7Days = (0L..6L).sumOf { byDay[last7Start.plusDays(it)] ?: 0 }
        val currentWeekSessions = (0L..6L).sumOf { dayOffset ->
            val d = weekStart.plusDays(dayOffset)
            if (d.isAfter(today)) 0 else (byDay[d] ?: 0)
        }

        // streak: consecutive days ending today or yesterday
        var streak = 0
        var cursor = if (byDay.containsKey(today)) today else today.minusDays(1)
        while (byDay.containsKey(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        if (!byDay.containsKey(today) && !byDay.containsKey(today.minusDays(1))) streak = 0

        // best streak
        val allDays = byDay.keys.sorted()
        var best = 0
        var run = 0
        var prev: java.time.LocalDate? = null
        for (d in allDays) {
            run = if (prev != null && d == prev.plusDays(1)) run + 1 else 1
            if (run > best) best = run
            prev = d
        }

        val recentDays = (27L downTo 0L).map { offset ->
            val d = today.minusDays(offset)
            TrainingCalendarDay(d.toEpochDay(), byDay[d] ?: 0)
        }

        return TrainingCalendarSummary(
            trainedDaysLast30 = trainedDaysLast30,
            sessionsLast7Days = sessionsLast7Days,
            currentWeekSessions = currentWeekSessions,
            currentStreakDays = streak,
            bestStreakDays = best,
            recentDays = recentDays,
        )
    }
}
