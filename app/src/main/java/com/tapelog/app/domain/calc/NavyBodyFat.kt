package com.tapelog.app.domain.calc

import kotlin.math.log10

/**
 * Método de la Marina de EE.UU. (US Navy circumference method).
 * Todas las entradas en centímetros. Devuelven % grasa corporal, o null si
 * las medidas no son válidas (diferencia de circunferencia <= 0).
 */
object NavyBodyFat {

    /** Hombre: cintura y cuello (altura en cm). */
    fun male(waistCm: Double, neckCm: Double, heightCm: Double): Double? {
        val diff = waistCm - neckCm
        if (!diff.isFinite() || !heightCm.isFinite() || diff <= 0 || heightCm !in 100.0..250.0) return null
        val denom = 1.0324 - 0.19077 * log10(diff) + 0.15456 * log10(heightCm)
        if (denom <= 0 || !denom.isFinite()) return null
        return (495.0 / denom - 450.0).takeIf { it.isFinite() && it in 0.0..100.0 }
    }

    /** Mujer: cintura + cadera - cuello (altura en cm). */
    fun female(waistCm: Double, hipsCm: Double, neckCm: Double, heightCm: Double): Double? {
        val diff = waistCm + hipsCm - neckCm
        if (!diff.isFinite() || !heightCm.isFinite() || diff <= 0 || heightCm !in 100.0..250.0) return null
        val denom = 1.29579 - 0.35004 * log10(diff) + 0.22100 * log10(heightCm)
        if (denom <= 0 || !denom.isFinite()) return null
        return (495.0 / denom - 450.0).takeIf { it.isFinite() && it in 0.0..100.0 }
    }

    /** Rama polimórfica según sexo; devuelve null si faltan datos del sexo. */
    fun calculate(
        sex: com.tapelog.app.domain.model.Sex?,
        waistCm: Double?,
        neckCm: Double?,
        hipsCm: Double?,
        heightCm: Double?,
    ): Double? {
        if (waistCm == null || neckCm == null || heightCm == null) return null
        return when (sex) {
            com.tapelog.app.domain.model.Sex.MALE -> male(waistCm, neckCm, heightCm)
            com.tapelog.app.domain.model.Sex.FEMALE ->
                if (hipsCm == null) null else female(waistCm, hipsCm, neckCm, heightCm)
            null -> null
        }
    }
}
