package com.tapelog.app.domain

import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.domain.model.Lift

/** Récord personal y fecha en la que se alcanzó por primera vez. */
data class PrEntry(val valueKg: Double?, val achievedAt: Long?)

/** PR actual de cada básico y del total SBD (solo con los tres levantamientos). */
data class StrengthPrs(
    val squat: PrEntry,
    val bench: PrEntry,
    val deadlift: PrEntry,
    val total: PrEntry,
)

object StrengthStats {

    /** Total SBD solo si el registro contiene los tres básicos. */
    fun sbdTotalKg(record: StrengthRecordEntity): Double? {
        val squat = record.squat1rmKg ?: return null
        val bench = record.bench1rmKg ?: return null
        val deadlift = record.deadlift1rmKg ?: return null
        val total = squat + bench + deadlift
        return if (total.isFinite() && total > 0.0) total else null
    }

    fun valueOf(record: StrengthRecordEntity, lift: Lift): Double? = when (lift) {
        Lift.SQUAT -> record.squat1rmKg
        Lift.BENCH -> record.bench1rmKg
        Lift.DEADLIFT -> record.deadlift1rmKg
    }

    fun personalRecords(records: List<StrengthRecordEntity>): StrengthPrs {
        val ascending = records.sortedBy { it.timestamp }
        return StrengthPrs(
            squat = prFor(ascending) { it.squat1rmKg },
            bench = prFor(ascending) { it.bench1rmKg },
            deadlift = prFor(ascending) { it.deadlift1rmKg },
            total = prFor(ascending) { sbdTotalKg(it) },
        )
    }

    private fun prFor(records: List<StrengthRecordEntity>, selector: (StrengthRecordEntity) -> Double?): PrEntry {
        var best: Double? = null
        var bestAt: Long? = null
        records.forEach { record ->
            val value = selector(record)
            if (value != null && value.isFinite() && value > 0.0) {
                // Primera vez que se alcanza el máximo actual.
                if (best == null || value > best!!) {
                    best = value
                    bestAt = record.timestamp
                }
            }
        }
        return PrEntry(best, bestAt)
    }

    /** Levantamientos en los que este registro superó a todos los anteriores. */
    fun newPrLifts(records: List<StrengthRecordEntity>, record: StrengthRecordEntity): Set<Lift> {
        val previous = records.filter { it.timestamp < record.timestamp || (it.timestamp == record.timestamp && it.id < record.id) }
        return Lift.entries.filter { lift ->
            val value = valueOf(record, lift) ?: return@filter false
            value > 0.0 && previous.mapNotNull { valueOf(it, lift) }.maxOrNull().let { it == null || value > it }
        }.toSet()
    }

    /** IDs de registros que, en su momento, establecieron un nuevo PR. */
    fun prRecordIds(records: List<StrengthRecordEntity>): Set<Long> {
        val ascending = records.sortedBy { it.timestamp }
        val best = mutableMapOf<Lift, Double>()
        val ids = mutableSetOf<Long>()
        ascending.forEach { record ->
            var isPr = false
            Lift.entries.forEach { lift ->
                val value = valueOf(record, lift)
                if (value != null && value > 0.0) {
                    val previous = best[lift]
                    if (previous == null || value > previous) {
                        best[lift] = value
                        isPr = true
                    }
                }
            }
            if (isPr) ids += record.id
        }
        return ids
    }

    /** Serie histórica del levantamiento (solo registros con valor). */
    fun series(records: List<StrengthRecordEntity>, lift: Lift): List<SeriesPoint> =
        records.asSequence()
            .mapNotNull { record -> valueOf(record, lift)?.let { SeriesPoint(record.timestamp, it) } }
            .sortedBy { it.timestamp }
            .toList()

    /** Serie histórica del total SBD (solo registros completos). */
    fun totalSeries(records: List<StrengthRecordEntity>): List<SeriesPoint> =
        records.asSequence()
            .mapNotNull { record -> sbdTotalKg(record)?.let { SeriesPoint(record.timestamp, it) } }
            .sortedBy { it.timestamp }
            .toList()
}
