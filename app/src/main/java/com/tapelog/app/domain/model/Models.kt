package com.tapelog.app.domain.model

enum class Sex { MALE, FEMALE }

enum class ActivityLevel(val label: String, val factor: Double) {
    SEDENTARY("Sedentario (poco o ningún ejercicio)", 1.2),
    LIGHT("Ligera (1-3 días/sem)", 1.375),
    MODERATE("Moderada (3-5 días/sem)", 1.55),
    HIGH("Alta (6-7 días/sem)", 1.725),
    VERY_HIGH("Muy alta (físico intensivo / doble sesión)", 1.9);
}

enum class WeightUnit(val label: String) { KG("kg"), LB("lb") }

enum class Lift(val label: String, val short: String) {
    SQUAT("Sentadilla", "SQ"),
    BENCH("Press de banca", "BP"),
    DEADLIFT("Peso muerto", "DL");
}

enum class CompareBaseline(val label: String) {
    LAST("Último registro anterior"),
    FIRST("Inicio / Baseline"),
    CUSTOM("Fecha específica");
}

data class Profile(
    val age: Int? = null,
    val sex: Sex? = null,
    val heightCm: Double? = null,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val preferredUnit: WeightUnit = WeightUnit.KG,
    val defaultBarWeightKg: Double = 20.0,
    val platesKgCsv: String = "25,20,15,10,5,2.5,1.25",
    val compareBaseline: CompareBaseline = CompareBaseline.LAST,
    /** Ponderación de una serie cuando el músculo es el principal. */
    val primaryMuscleSetWeight: Double = 1.0,
    /** Ponderación de una serie cuando el músculo es secundario. */
    val secondaryMuscleSetWeight: Double = 0.5,
    /** Si se cuenta el volumen indirecto (músculos secundarios) en el volumen ponderado. */
    val includeIndirectMuscleVolume: Boolean = true,
    val trainingReminderEnabled: Boolean = false,
    val trainingReminderHour: Int = 18,
    val trainingReminderMinute: Int = 0,
    val weighInReminderEnabled: Boolean = false,
    val weighInReminderHour: Int = 8,
    val weighInReminderMinute: Int = 0,
)
