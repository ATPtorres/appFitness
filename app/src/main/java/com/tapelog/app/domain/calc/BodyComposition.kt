package com.tapelog.app.domain.calc

object BodyComposition {

    /** Masa grasa en kg = peso * (%PGC / 100). */
    fun fatMassKg(weightKg: Double, pgc: Double): Double =
        if (weightKg.isFinite() && weightKg >= 0.0 && pgc.isFinite() && pgc in 0.0..100.0) weightKg * (pgc / 100.0) else 0.0

    /** Masa libre de grasa (FFM) en kg. */
    fun ffmKg(weightKg: Double, pgc: Double): Double = weightKg - fatMassKg(weightKg, pgc)

    /** FFMI sin normalizar = FFM(kg) / altura(m)^2. */
    fun ffmiRaw(ffmKg: Double, heightCm: Double): Double {
        val m = heightCm / 100.0
        if (!m.isFinite() || m <= 0) return 0.0
        return ffmKg / (m * m)
    }

    /** FFMI normalizado a 1.80 m: ffmi + 6.1 * (1.80 - alturaM). */
    fun ffmiNormalized(ffmiRaw: Double, heightCm: Double): Double {
        val m = heightCm / 100.0
        if (!m.isFinite() || m <= 0.0) return 0.0
        return ffmiRaw + 6.1 * (1.80 - m)
    }

    data class Composition(
        val fatMassKg: Double,
        val ffmKg: Double,
        val ffmiRaw: Double,
        val ffmiNormalized: Double,
    )

    fun compute(weightKg: Double, pgc: Double, heightCm: Double): Composition {
        val fat = fatMassKg(weightKg, pgc)
        val ffm = ffmKg(weightKg, pgc)
        val raw = ffmiRaw(ffm, heightCm)
        return Composition(fat, ffm, raw, ffmiNormalized(raw, heightCm))
    }

    /** Lectura orientativa del FFMI normalizado (rangos muy generales de referencia). */
    fun ffmiReference(ffmiNorm: Double): String = when {
        ffmiNorm < 17.5 -> "Bajo / delgado"
        ffmiNorm < 19.5 -> "Promedio"
        ffmiNorm < 21.0 -> "Atlético"
        ffmiNorm < 23.0 -> "Músculo bien desarrollado"
        else -> "Muy alto (posibles ayudas / genética excepcional)"
    }
}
