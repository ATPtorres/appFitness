package com.tapelog.app.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object Format {
    private val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale("es"))
    private val dateTimeFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es"))

    fun date(epochMs: Long): String = dateFmt.format(Date(epochMs))
    fun dateTime(epochMs: Long): String = dateTimeFmt.format(Date(epochMs))

    /** Formatea un Double nulo con un decimal; "--" si es nulo. */
    fun num(value: Double?, decimals: Int = 1): String {
        if (value == null) return "--"
        return String.format(Locale.US, "%.${decimals}f", value)
    }

    /** Diferencia con signo, p. ej. +1.2 kg / -0.8 %. */
    fun signed(value: Double?, decimals: Int = 1, unit: String = ""): String {
        if (value == null) return "--"
        val sign = if (value >= 0) "+" else ""
        val tail = if (unit.isBlank()) "" else " $unit"
        return "$sign${String.format(Locale.US, "%.${decimals}f", value)}$tail"
    }

    fun percent(value: Double?): String = if (value == null) "--" else "${String.format(Locale.US, "%.1f", value)}%"

    /** Redondeo práctico para cargas: a 0.5 kg o a 1 lb. */
    fun roundPlateWeight(value: Double, toWholePound: Boolean): Double =
        if (toWholePound) value.roundToLong().toDouble() else kotlin.math.round(value * 2) / 2.0
}
