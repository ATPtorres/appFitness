package com.tapelog.app.domain.calc

/** Peso y % de grasa de un momento concreto. */
data class BodySnapshot(
    val weightKg: Double,
    val bodyFatPct: Double,
) {
    val fatMassKg: Double get() = weightKg * bodyFatPct / 100.0
    val leanMassKg: Double get() = weightKg - fatMassKg
}

/**
 * Cambios de composición entre dos registros.
 * Los deltas son "actual - inicio" en kg.
 */
data class RecompositionResult(
    val start: BodySnapshot,
    val current: BodySnapshot,
    val fatChangeKg: Double,
    val leanChangeKg: Double,
) {
    val fatLostKg: Double get() = (-fatChangeKg).coerceAtLeast(0.0)
    val fatGainedKg: Double get() = fatChangeKg.coerceAtLeast(0.0)
    val leanGainedKg: Double get() = leanChangeKg.coerceAtLeast(0.0)
    val leanLostKg: Double get() = (-leanChangeKg).coerceAtLeast(0.0)

    val isRecomposition: Boolean get() = fatChangeKg < 0.0 && leanChangeKg > 0.0
    val isImproved: Boolean get() = fatChangeKg < 0.0 || leanChangeKg > 0.0
}

object RecompositionAnalyzer {

    /** Devuelve null si falta algún dato o está fuera de rango. */
    fun snapshot(weightKg: Double?, bodyFatPct: Double?): BodySnapshot? {
        if (weightKg == null || bodyFatPct == null) return null
        if (!weightKg.isFinite() || weightKg !in 20.0..500.0) return null
        if (!bodyFatPct.isFinite() || bodyFatPct !in 0.0..100.0) return null
        return BodySnapshot(weightKg, bodyFatPct)
    }

    fun analyze(start: BodySnapshot?, current: BodySnapshot?): RecompositionResult? {
        if (start == null || current == null) return null
        return RecompositionResult(
            start = start,
            current = current,
            fatChangeKg = current.fatMassKg - start.fatMassKg,
            leanChangeKg = current.leanMassKg - start.leanMassKg,
        )
    }
}
