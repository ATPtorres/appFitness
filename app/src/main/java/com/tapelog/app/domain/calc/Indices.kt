package com.tapelog.app.domain.calc


object Indices {

    /** Relación cintura-cadera. */
    fun whr(waistCm: Double?, hipsCm: Double?): Double? =
        if (waistCm != null && hipsCm != null && hipsCm > 0) waistCm / hipsCm else null

    /** Relación cintura-estatura. */
    fun whtr(waistCm: Double?, heightCm: Double?): Double? =
        if (waistCm != null && heightCm != null && heightCm > 0) waistCm / heightCm else null

    data class WeeklyRate(
        val changeTotal: Double,
        val daysBetween: Long,
        val perWeek: Double,
        val perDay: Double,
    )

    /** Ritmo promedio semanal entre dos fechas para una métrica. */
    fun weeklyRate(prevMs: Long, currMs: Long, prevValue: Double?, currValue: Double?): WeeklyRate? {
        if (prevValue == null || currValue == null) return null
        val days = (currMs - prevMs) / 86_400_000.0
        if (days <= 0.0) return null
        val total = currValue - prevValue
        return WeeklyRate(
            changeTotal = total,
            daysBetween = days.toLong(),
            perWeek = if (days > 0) total / days * 7.0 else 0.0,
            perDay = if (days > 0) total / days else 0.0,
        )
    }
}
