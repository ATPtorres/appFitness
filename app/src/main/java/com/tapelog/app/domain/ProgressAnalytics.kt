package com.tapelog.app.domain

import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.domain.calc.BodyComposition

/** Métricas disponibles en la pantalla de análisis. */
enum class ProgressMetric(val label: String, val unit: String) {
    WEIGHT("Peso", "kg"),
    BODY_FAT("% grasa", "%"),
    FFMI("FFMI", ""),
    FFM("Masa magra", "kg"),
    CHEST("Pecho", "cm"),
    WAIST("Cintura", "cm"),
    ARM("Brazo", "cm"),
    FOREARM("Antebrazo", "cm"),
    THIGH("Muslo", "cm"),
    CALF("Pantorrilla", "cm"),
    BENCH("Banca", "kg"),
    SQUAT("Sentadilla", "kg"),
    DEADLIFT("Peso muerto", "kg"),
    SBD_TOTAL("SBD Total", "kg");

    val isStrength: Boolean
        get() = this == SQUAT || this == BENCH || this == DEADLIFT || this == SBD_TOTAL
}

/** Filtros temporales del análisis. */
enum class ProgressRange(val label: String, val days: Int?) {
    D30("30 días", 30),
    D90("90 días", 90),
    YEAR("1 año", 365),
    ALL("Todo", null),
}

data class SeriesSummary(
    val initial: Double?,
    val current: Double?,
    val absChange: Double?,
    val pctChange: Double?,
    val points: Int,
) {
    val hasData: Boolean get() = initial != null && current != null
}

object ProgressAnalytics {

    fun bodyValue(
        record: MeasurementRecordEntity,
        metric: ProgressMetric,
        defaultHeightCm: Double? = null,
    ): Double? = when (metric) {
        ProgressMetric.WEIGHT -> record.weightKg
        ProgressMetric.BODY_FAT -> record.effectivePgc
        ProgressMetric.CHEST -> record.chestCm
        ProgressMetric.WAIST -> record.waistCm
        ProgressMetric.ARM -> record.armCm
        ProgressMetric.FOREARM -> record.forearmCm
        ProgressMetric.THIGH -> record.thighCm
        ProgressMetric.CALF -> record.calfCm
        ProgressMetric.FFMI, ProgressMetric.FFM -> {
            val weight = record.weightKg
            val pgc = record.effectivePgc
            val height = record.heightCm ?: defaultHeightCm
            if (weight == null || pgc == null || height == null || height <= 0.0) {
                null
            } else {
                val comp = BodyComposition.compute(weight, pgc, height)
                if (metric == ProgressMetric.FFMI) comp.ffmiNormalized else comp.ffmKg
            }
        }
        else -> null
    }

    fun strengthValue(record: StrengthRecordEntity, metric: ProgressMetric): Double? = when (metric) {
        ProgressMetric.SQUAT -> record.squat1rmKg
        ProgressMetric.BENCH -> record.bench1rmKg
        ProgressMetric.DEADLIFT -> record.deadlift1rmKg
        ProgressMetric.SBD_TOTAL -> StrengthStats.sbdTotalKg(record)
        else -> null
    }

    fun cutoff(range: ProgressRange, nowMs: Long = System.currentTimeMillis()): Long? =
        range.days?.let { nowMs - it * 86_400_000L }

    fun bodySeries(
        records: List<MeasurementRecordEntity>,
        metric: ProgressMetric,
        range: ProgressRange,
        nowMs: Long = System.currentTimeMillis(),
        defaultHeightCm: Double? = null,
    ): List<SeriesPoint> = filterByRange(
        records.mapNotNull { record ->
            bodyValue(record, metric, defaultHeightCm)?.takeIf { it.isFinite() }
                ?.let { SeriesPoint(record.timestamp, it) }
        },
        range,
        nowMs,
    )

    fun strengthSeries(
        records: List<StrengthRecordEntity>,
        metric: ProgressMetric,
        range: ProgressRange,
        nowMs: Long = System.currentTimeMillis(),
    ): List<SeriesPoint> = filterByRange(
        records.mapNotNull { record ->
            strengthValue(record, metric)?.takeIf { it.isFinite() && it > 0.0 }
                ?.let { SeriesPoint(record.timestamp, it) }
        },
        range,
        nowMs,
    )

    fun filterByRange(points: List<SeriesPoint>, range: ProgressRange, nowMs: Long = System.currentTimeMillis()): List<SeriesPoint> {
        val cutoff = cutoff(range, nowMs)
        return points.asSequence()
            .filter { cutoff == null || it.timestamp >= cutoff }
            .sortedBy { it.timestamp }
            .toList()
    }

    fun summarize(points: List<SeriesPoint>): SeriesSummary {
        val sorted = points.sortedBy { it.timestamp }
        val initial = sorted.firstOrNull()?.value
        val current = sorted.lastOrNull()?.value
        val abs = if (initial != null && current != null) current - initial else null
        val pct = if (initial != null && current != null && initial != 0.0) abs!! / initial * 100.0 else null
        return SeriesSummary(initial, current, abs, pct, sorted.size)
    }
}
