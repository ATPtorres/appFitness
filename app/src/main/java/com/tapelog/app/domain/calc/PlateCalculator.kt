package com.tapelog.app.domain.calc

import kotlin.math.roundToInt

/** Calculadora de discos por lado. Todas las cantidades deben usar la misma unidad. */
object PlateCalculator {
    data class PlateItem(val plateWeight: Double, val perSide: Int)

    data class Plan(
        val items: List<PlateItem>,
        val achievedTotal: Double,
        val targetTotal: Double,
        val barWeight: Double,
    ) {
        val deltaKg: Double get() = achievedTotal - targetTotal
        val platesPerSideText: String
            get() = items.filter { it.perSide > 0 }.joinToString(" + ") {
                "${it.plateWeight} x${it.perSide}"
            }.ifBlank { "Sin discos" }
    }

    /**
     * Encuentra una combinación exacta o la más cercana por debajo del objetivo.
     * Minimiza la cantidad de discos por lado; resolución de 0.01 kg/lb.
     */
    fun plan(targetTotal: Double, barWeight: Double, available: List<Double>): Plan {
        require(targetTotal.isFinite() && barWeight.isFinite() && targetTotal >= barWeight && barWeight >= 0.0)
        val plates = available.filter { it.isFinite() && it > 0.0 }
            .map { (it * 100.0).roundToInt() }.distinct().filter { it > 0 }.sortedDescending()
        val required = ((targetTotal - barWeight) * 50.0).roundToInt()
        if (required <= 0 || plates.isEmpty()) return Plan(emptyList(), barWeight, targetTotal, barWeight)
        require(required <= 100_000) { "El peso objetivo es demasiado alto." }

        val infinity = Int.MAX_VALUE / 4
        val best = IntArray(required + 1) { infinity }
        val previousPlate = IntArray(required + 1) { -1 }
        best[0] = 0
        for (sum in 1..required) {
            for (plate in plates) {
                if (plate > sum) continue
                val candidate = best[sum - plate] + 1
                if (candidate < best[sum]) {
                    best[sum] = candidate
                    previousPlate[sum] = plate
                }
            }
        }
        val achievedUnits = (required downTo 0).firstOrNull { best[it] < infinity } ?: 0
        val counts = linkedMapOf<Int, Int>()
        var remaining = achievedUnits
        while (remaining > 0) {
            val plate = previousPlate[remaining]
            if (plate <= 0) break
            counts[plate] = (counts[plate] ?: 0) + 1
            remaining -= plate
        }
        val items = counts.entries.sortedByDescending { it.key }.map {
            PlateItem(it.key / 100.0, it.value)
        }
        val achieved = barWeight + achievedUnits / 50.0
        return Plan(items, achieved, targetTotal, barWeight)
    }
}
