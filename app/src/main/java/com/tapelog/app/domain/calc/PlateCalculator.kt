package com.tapelog.app.domain.calc

/**
 * Calculadora de discos por lado de la barra.
 * Todos los pesos en la misma unidad (kg o lb); el plan se calcula con
 * pesos por lado = (objetivo - barra) / 2.
 */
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
     * @param targetTotal peso total objetivo (barra + discos).
     * @param barWeight peso de la barra.
     * @param available pesos de discos disponibles (una sola cara, sin duplicar).
     * Algoritmo voraz: toma el disco más grande que quepa, acumula por lado.
     */
    fun plan(targetTotal: Double, barWeight: Double, available: List<Double>): Plan {
        val sorted = available.filter { it > 0 }.sortedDescending()
        var remainingPerSide = (targetTotal - barWeight) / 2.0
        val items = mutableListOf<PlateItem>()
        for (plate in sorted) {
            if (remainingPerSide <= 0.0001) break
            val count = (remainingPerSide / plate).toInt()
            if (count > 0) {
                items.add(PlateItem(plate, count))
                remainingPerSide -= count * plate
            }
        }
        val achieved = barWeight + 2.0 * items.sumOf { it.plateWeight * it.perSide }
        return Plan(items, achieved, targetTotal, barWeight)
    }
}
