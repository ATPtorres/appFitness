package com.tapelog.app.domain.model

import java.text.Normalizer
import java.util.Locale

/**
 * Catálogo de categorías de ejercicio: dónde o cómo se ejecuta.
 *
 * El identificador estable es [name]; nunca se guarda el nombre visible como texto libre,
 * igual que en [MuscleGroup].
 */
enum class ExerciseCategory(val displayName: String) {
    GYM("Gimnasio"),
    BODYWEIGHT("Calistenia / peso corporal");

    companion object {
        /** Categoría segura para datos antiguos y respaldos previos. */
        val DEFAULT: ExerciseCategory = GYM

        /**
         * Interpreta un identificador (GYM) o un nombre visible/heredado ("Gimnasio").
         * Devuelve null si el texto no corresponde a ninguna categoría.
         */
        fun fromStorage(value: String?): ExerciseCategory? {
            if (value.isNullOrBlank()) return null
            val normalized = normalize(value)
            return entries.firstOrNull { category ->
                normalize(category.name) == normalized || normalize(category.displayName) == normalized
            } ?: legacyAliases[normalized]
        }

        /** Como [fromStorage], pero cae en [DEFAULT] para no perder ejercicios antiguos. */
        fun fromLegacy(value: String?): ExerciseCategory = fromStorage(value) ?: DEFAULT

        private fun normalize(value: String): String =
            Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .lowercase(Locale.ROOT)
                .replace(Regex("\\s+"), " ")

        private val legacyAliases: Map<String, ExerciseCategory> = mapOf(
            "gimnasio" to GYM,
            "gym" to GYM,
            "peso libre" to GYM,
            "calistenia" to BODYWEIGHT,
            "peso corporal" to BODYWEIGHT,
            "bodyweight" to BODYWEIGHT,
            "body weight" to BODYWEIGHT,
        )
    }
}
