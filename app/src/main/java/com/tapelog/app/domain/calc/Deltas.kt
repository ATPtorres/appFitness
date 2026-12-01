package com.tapelog.app.domain.calc

import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.domain.model.Lift

data class DeltaRow(
    val label: String,
    val previous: Double?,
    val current: Double?,
    val unit: String,
) {
    val absDiff: Double? = if (previous != null && current != null) current - previous else null
    val pctDiff: Double? = if (previous != null && previous != 0.0 && current != null)
        (current - previous) / previous * 100.0 else null
}

object Deltas {

    fun measures(prev: MeasurementRecordEntity?, curr: MeasurementRecordEntity): List<DeltaRow> = listOf(
        DeltaRow("Peso", prev?.weightKg, curr.weightKg, "kg"),
        DeltaRow("Grasa % (Marina)", prev?.bodyFatPctComputed ?: prev?.bodyFatPctManual,
            curr.bodyFatPctComputed ?: curr.bodyFatPctManual, "%"),
        DeltaRow("Cuello", prev?.neckCm, curr.neckCm, "cm"),
        DeltaRow("Cintura", prev?.waistCm, curr.waistCm, "cm"),
        DeltaRow("Cadera", prev?.hipsCm, curr.hipsCm, "cm"),
        DeltaRow("Pecho", prev?.chestCm, curr.chestCm, "cm"),
        DeltaRow("Bajo pecho", prev?.underbustCm, curr.underbustCm, "cm"),
        DeltaRow("Brazo", prev?.armCm, curr.armCm, "cm"),
        DeltaRow("Antebrazo", prev?.forearmCm, curr.forearmCm, "cm"),
        DeltaRow("Muslo", prev?.thighCm, curr.thighCm, "cm"),
        DeltaRow("Pantorrilla", prev?.calfCm, curr.calfCm, "cm"),
    )

    /** Valores en kg internos; la UI los convierte a lb según la preferencia del perfil. */
    fun lifts(prev: MeasurementRecordEntity?, curr: MeasurementRecordEntity): List<DeltaRow> =
        Lift.entries.map { lift ->
            val p = when (lift) {
                Lift.SQUAT -> prev?.squat1rmKg
                Lift.BENCH -> prev?.bench1rmKg
                Lift.DEADLIFT -> prev?.deadlift1rmKg
            }
            val c = when (lift) {
                Lift.SQUAT -> curr.squat1rmKg
                Lift.BENCH -> curr.bench1rmKg
                Lift.DEADLIFT -> curr.deadlift1rmKg
            }
            DeltaRow(lift.label, p, c, "kg")
        }

    /** Suma de los tres 1RM (en kg) cuando haya datos. */
    fun totalSbdKg(record: MeasurementRecordEntity?): Double? {
        if (record == null) return null
        val parts = listOf(record.squat1rmKg, record.bench1rmKg, record.deadlift1rmKg)
        if (parts.all { it == null }) return null
        return parts.filterNotNull().sum()
    }
}
