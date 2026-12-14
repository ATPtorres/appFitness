package com.tapelog.app.domain.model

import java.text.Normalizer
import java.util.Locale

/**
 * Catálogo fijo de grupos musculares.
 *
 * El identificador estable es [name]; nunca se guarda el nombre visible como texto libre.
 * [color] queda disponible para estadísticas y gráficos.
 */
enum class MuscleGroup(val displayName: String, val color: Long) {
    CHEST("Pecho", 0xFFE57373),
    LATS("Dorsal", 0xFF64B5F6),
    UPPER_BACK("Espalda alta", 0xFF7986CB),
    TRAPS("Trapecio", 0xFFBA68C8),
    LATERAL_DELTS("Hombro lateral", 0xFF4DD0E1),
    REAR_DELTS("Hombro posterior", 0xFF4DB6AC),
    FRONT_DELTS("Hombro anterior", 0xFF81C784),
    TRICEPS("Tríceps", 0xFFFFB74D),
    BICEPS("Bíceps", 0xFFFFD54F),
    NECK("Cuello", 0xFFA1887F),
    LOWER_BACK("Espalda baja", 0xFF90A4AE),
    ABDOMEN("Abdomen", 0xFFFF7043),
    QUADS("Cuádriceps", 0xFF9575CD),
    HAMSTRINGS("Isquiotibiales", 0xFFF06292),
    GLUTES("Glúteos", 0xFFA5D6A7),
    CALVES("Gemelos", 0xFFFF8A65),
    SOLEUS("Sóleo", 0xFF4FC3F7),
    ADDUCTORS("Aductores", 0xFFAED581),
    ABDUCTORS("Abductores", 0xFFDCE775),
    FOREARMS("Antebrazo", 0xFFB0BEC5);

    companion object {
        /** Grupo seguro para datos antiguos sin clasificar. */
        val DEFAULT: MuscleGroup = UPPER_BACK

        /**
         * Interpreta un identificador (CHEST) o un nombre visible/heredado ("Pecho").
         * Devuelve null si el texto no corresponde a ningún grupo.
         */
        fun fromStorage(value: String?): MuscleGroup? {
            if (value.isNullOrBlank()) return null
            val normalized = normalize(value)
            return entries.firstOrNull { group ->
                normalize(group.name) == normalized || normalize(group.displayName) == normalized
            } ?: legacyAliases[normalized]
        }

        /** Como [fromStorage], pero cae en [DEFAULT] para no perder ejercicios antiguos. */
        fun fromLegacy(value: String?): MuscleGroup = fromStorage(value) ?: DEFAULT

        /** Lee una lista de identificadores separados por comas. Ignora duplicados y valores inválidos. */
        fun fromCsv(value: String?): List<MuscleGroup> =
            value?.split(',')
                ?.mapNotNull { fromStorage(it) }
                ?.distinct()
                .orEmpty()

        /** Serializa una colección de músculos usando el identificador estable. */
        fun toCsv(groups: Collection<MuscleGroup>): String =
            groups.distinct().joinToString(",") { it.name }

        private fun normalize(value: String): String =
            Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .lowercase(Locale.ROOT)
                .replace(Regex("\\s+"), " ")

        private val legacyAliases: Map<String, MuscleGroup> = mapOf(
            "pectoral" to CHEST,
            "pectorales" to CHEST,
            "dorsales" to LATS,
            "lat" to LATS,
            "espalda" to UPPER_BACK,
            "back" to UPPER_BACK,
            "trapecios" to TRAPS,
            "hombros" to FRONT_DELTS,
            "deltoides" to FRONT_DELTS,
            "deltoide lateral" to LATERAL_DELTS,
            "deltoide posterior" to REAR_DELTS,
            "deltoide anterior" to FRONT_DELTS,
            "triceps braquial" to TRICEPS,
            "biceps braquial" to BICEPS,
            "lumbares" to LOWER_BACK,
            "abdomen" to ABDOMEN,
            "abdominales" to ABDOMEN,
            "abs" to ABDOMEN,
            "piernas" to QUADS,
            "pierna" to QUADS,
            "cuadriceps" to QUADS,
            "femoral" to HAMSTRINGS,
            "femorales" to HAMSTRINGS,
            "gluteo" to GLUTES,
            "gemelo" to CALVES,
            "sóleo" to SOLEUS,
            "soleo" to SOLEUS,
            "antebrazos" to FOREARMS,
        )
    }
}
