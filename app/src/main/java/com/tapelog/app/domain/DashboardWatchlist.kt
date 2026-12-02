package com.tapelog.app.domain

/**
 * Métricas favoritas del Dashboard: se muestran primero y en el orden elegido.
 * Una lista vacía significa que el usuario desactivó todas las métricas.
 */
object DashboardWatchlist {

    val DEFAULT: List<ProgressMetric> = listOf(
        ProgressMetric.WEIGHT,
        ProgressMetric.BODY_FAT,
        ProgressMetric.FFMI,
        ProgressMetric.FFM,
        ProgressMetric.BENCH,
        ProgressMetric.SQUAT,
        ProgressMetric.DEADLIFT,
    )

    /** null = nunca se guardó (usa [DEFAULT]); cadena vacía = selección vacía explícita. */
    fun parse(stored: String?): List<ProgressMetric> {
        if (stored == null) return DEFAULT
        if (stored.isBlank()) return emptyList()
        return stored.split(',')
            .mapNotNull { name -> ProgressMetric.entries.firstOrNull { it.name == name.trim() } }
            .distinct()
    }

    fun serialize(metrics: List<ProgressMetric>): String =
        metrics.distinct().joinToString(",") { it.name }
}
