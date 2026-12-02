package com.tapelog.app.domain.model

/** Tipo de foto de progreso. Se guarda como texto para mantener compatibilidad con respaldos. */
enum class PhotoType(val label: String) {
    FRONT("Frente"),
    SIDE("Perfil"),
    BACK("Espalda"),
    UNKNOWN("Sin clasificar");

    companion object {
        val selectable: List<PhotoType> = listOf(FRONT, SIDE, BACK)

        fun fromStorage(value: String?): PhotoType =
            entries.firstOrNull { it.name == value } ?: UNKNOWN
    }
}
