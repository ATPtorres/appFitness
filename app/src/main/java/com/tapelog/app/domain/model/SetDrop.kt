package com.tapelog.app.domain.model

/**
 * Una bajada de peso/repeticiones dentro de una serie (dropset).
 *
 * El peso se guarda siempre en kilogramos, igual que en el resto del modelo.
 * La representación persistida es un CSV compacto `pesoKg:repeticiones:completado;…`
 * (el flag de completado es opcional para compatibilidad con `pesoKg:repeticiones`).
 */
data class SetDrop(
    val weightKg: Double,
    val repetitions: Int,
    val isCompleted: Boolean = false,
) {
    /** Volumen del drop (solo cuando está completado). */
    val volumeKg: Double
        get() = if (isCompleted && weightKg.isFinite() && weightKg > 0.0 && repetitions > 0) weightKg * repetitions else 0.0

    /** Volumen potencial, ignorando el estado de completado. */
    val potentialVolumeKg: Double
        get() = if (weightKg.isFinite() && weightKg > 0.0 && repetitions > 0) weightKg * repetitions else 0.0
}

object SetDrops {
    private const val SEPARATOR = ';'
    private const val VALUE_SEPARATOR = ':'

    fun parse(csv: String?): List<SetDrop> {
        if (csv.isNullOrBlank()) return emptyList()
        return csv.split(SEPARATOR).mapNotNull { segment ->
            val parts = segment.trim().split(VALUE_SEPARATOR)
            if (parts.size !in 2..3) return@mapNotNull null
            val weight = parts[0].trim().replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            val reps = parts[1].trim().toIntOrNull() ?: return@mapNotNull null
            val completed = when (parts.getOrNull(2)?.trim()) {
                // Compatibilidad: drops antiguos (sin flag) se consideran completados.
                null, "" -> true
                "1", "true" -> true
                "0", "false" -> false
                else -> return@mapNotNull null
            }
            if (!weight.isFinite() || weight < 0.0 || reps < 0) return@mapNotNull null
            SetDrop(weight, reps, completed)
        }
    }

    fun encode(drops: List<SetDrop>): String = drops.joinToString(SEPARATOR.toString()) { drop ->
        "${formatKg(drop.weightKg)}$VALUE_SEPARATOR${drop.repetitions}$VALUE_SEPARATOR${if (drop.isCompleted) 1 else 0}"
    }

    fun totalVolumeKg(csv: String?): Double = parse(csv).sumOf { it.volumeKg }

    private fun formatKg(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
