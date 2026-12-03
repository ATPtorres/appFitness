package com.tapelog.app.domain

/** Utilidades puras del reordenamiento drag & drop de ejercicios durante una sesión. */
object WorkoutReordering {
    /** Mueve el elemento de [fromIndex] a [toIndex] conservando el resto del orden. */
    fun move(ids: List<Long>, fromIndex: Int, toIndex: Int): List<Long> {
        if (fromIndex !in ids.indices || toIndex !in ids.indices || fromIndex == toIndex) return ids
        return ids.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }

    /**
     * Índice de inserción para el ejercicio arrastrado según su centro visual.
     * [centers] contiene pares (id, centro vertical) de los ejercicios visibles en el orden
     * actual. Se cuentan los centros que quedan por encima; así un movimiento pequeño no
     * reordena y el intercambio ocurre justo al cruzar el centro del vecino.
     */
    fun targetIndex(
        centers: List<Pair<Long, Float>>,
        draggedId: Long,
        draggedCenter: Float,
    ): Int = centers.count { (id, center) -> id != draggedId && center < draggedCenter }
}
