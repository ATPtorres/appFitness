package com.tapelog.app.domain.calc

/**
 * Clasificación orientativa del FFMI normalizado a 1.80 m.
 * Los rangos son una referencia educativa, no un diagnóstico.
 */
data class FfmiLevel(
    val label: String,
    val min: Double,
    val max: Double?,
    val description: String,
)

object FfmiRank {

    const val SCALE_MIN = 14.0
    const val SCALE_MAX = 30.0

    val levels: List<FfmiLevel> = listOf(
        FfmiLevel(
            label = "Novato",
            min = Double.NEGATIVE_INFINITY,
            max = 18.0,
            description = "Masa muscular por debajo de la media. Hay margen amplio de progreso entrenando fuerza y comiendo suficiente proteína.",
        ),
        FfmiLevel(
            label = "Intermedio",
            min = 18.0,
            max = 20.0,
            description = "Has construido una base sólida de músculo. Progresa con sobrecarga progresiva y constancia.",
        ),
        FfmiLevel(
            label = "Avanzado",
            min = 20.0,
            max = 22.0,
            description = "Nivel por encima de la media, típico de varios años de entrenamiento estructurado.",
        ),
        FfmiLevel(
            label = "Elite Natural",
            min = 22.0,
            max = 24.0,
            description = "Muy cerca del techo natural para la mayoría. Requiere genética favorable y años de trabajo dedicado.",
        ),
        FfmiLevel(
            label = "Excepcional",
            min = 24.0,
            max = 25.0,
            description = "Rango alcanzable solo por una minoría con genética sobresaliente y entrenamiento muy prolongado.",
        ),
        FfmiLevel(
            label = "Extremadamente raro",
            min = 25.0,
            max = null,
            description = "Por encima del rango natural habitual. Revisa la medición de estatura, peso y grasa antes de sacar conclusiones.",
        ),
    )

    /** Nivel para un FFMI normalizado, o null si el valor no es utilizable. */
    fun levelOf(ffmiNormalized: Double?): FfmiLevel? {
        if (ffmiNormalized == null || !ffmiNormalized.isFinite() || ffmiNormalized <= 0.0) return null
        return levels.firstOrNull { level ->
            ffmiNormalized >= level.min && (level.max == null || ffmiNormalized < level.max)
        } ?: levels.last()
    }

    /** Posición 0..1 dentro de la escala visual 14–30. */
    fun fraction(ffmiNormalized: Double?): Float {
        if (ffmiNormalized == null || !ffmiNormalized.isFinite()) return 0f
        return ((ffmiNormalized - SCALE_MIN) / (SCALE_MAX - SCALE_MIN)).toFloat().coerceIn(0f, 1f)
    }

    /** Siguiente nivel, útil para indicar cuánto falta. */
    fun nextLevel(ffmiNormalized: Double?): FfmiLevel? {
        val current = levelOf(ffmiNormalized) ?: return levels.first()
        val index = levels.indexOf(current)
        return levels.getOrNull(index + 1)
    }
}
