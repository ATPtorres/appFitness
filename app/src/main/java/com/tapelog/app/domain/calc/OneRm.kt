package com.tapelog.app.domain.calc

import com.tapelog.app.core.Format
import com.tapelog.app.core.toKg
import com.tapelog.app.core.fromKg
import com.tapelog.app.domain.model.WeightUnit
import kotlin.math.roundToInt

/**
 * Cálculo de 1RM con Epley y Brzycki, y tabla de cargas sugeridas 1-15 reps.
 */
object OneRm {

    /** Epley: 1RM = w * (1 + r/30); con r = 1 el 1RM = w. */
    fun epley(weight: Double, reps: Int): Double =
        if (!weight.isFinite() || weight <= 0.0 || reps !in 1..15) 0.0
        else if (reps == 1) weight else weight * (1.0 + reps / 30.0)

    /** Brzycki: 1RM = w * 36 / (37 - r); válido para r <= 12. */
    fun brzycki(weight: Double, reps: Int): Double? =
        if (weight.isFinite() && weight > 0.0 && reps in 2..12) weight * 36.0 / (37.0 - reps) else null

    /** Estimador principal: Epley; promedia con Brzycki cuando es válido. */
    fun estimate(weight: Double, reps: Int): Double {
        val ep = epley(weight, reps)
        val br = brzycki(weight, reps)
        return if (br == null) ep else (ep + br) / 2.0
    }

    data class RepRow(
        val reps: Int,
        val pctOfOneRm: Double,      // % aproximado del 1RM (vía Epley)
        val suggestedWeight: Double, // en la unidad elegida, redondeado
        val zone: String,
    )

    fun zoneFor(reps: Int): String = when (reps) {
        in 1..5 -> "Fuerza máxima"
        in 6..10 -> "Hipertrofia media"
        else -> "Hipertrofia / resistencia"
    }

    /**
     * Tabla 1-15 repeticiones a partir de un 1RM (ya en la unidad destino).
     * Peso sugerido inversión de Epley: w = 1RM / (1 + r/30), redondeado a
     * 0.5 kg o 1 lb según unidad.
     */
    fun table(oneRmInUnit: Double, unit: WeightUnit): List<RepRow> {
        val toWholePound = unit == WeightUnit.LB
        return (1..15).map { r ->
            val pct = 100.0 / (1.0 + r / 30.0)
            val rawInUnit = oneRmInUnit / (1.0 + r / 30.0)
            RepRow(
                reps = r,
                pctOfOneRm = pct,
                suggestedWeight = Format.roundPlateWeight(rawInUnit, toWholePound),
                zone = zoneFor(r),
            )
        }
    }

    /** Convierte un peso entrado en una unidad al 1RM interno almacenado en kg. */
    fun enteredToKg(weightInUnit: Double, reps: Int, unit: WeightUnit): Double =
        estimate(weightInUnit, reps).toKg(unit)

    /** Presenta un 1RM almacenado en kg en la unidad elegida. */
    fun display(oneRmKg: Double, unit: WeightUnit): Double = oneRmKg.fromKg(unit)

    fun repsInputValid(text: String): Boolean =
        text.toIntOrNull()?.let { it in 1..15 } ?: false

    fun clampReps(text: String): Int = text.toIntOrNull()?.coerceIn(1, 15) ?: 1
}
