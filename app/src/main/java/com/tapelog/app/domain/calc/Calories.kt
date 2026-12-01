package com.tapelog.app.domain.calc

import com.tapelog.app.domain.model.ActivityLevel
import com.tapelog.app.domain.model.Sex

/**
 * TMB por Mifflin-St Jeor y TDEE por factor de actividad.
 */
object CalorieCalc {

    fun bmrMifflin(sex: Sex?, weightKg: Double, heightCm: Double, age: Int?): Double? {
        if (sex == null || age == null || age !in 13..100 || !weightKg.isFinite() || !heightCm.isFinite() || weightKg !in 20.0..500.0 || heightCm !in 100.0..250.0) return null
        return when (sex) {
            Sex.MALE -> 10.0 * weightKg + 6.25 * heightCm - 5.0 * age + 5.0
            Sex.FEMALE -> 10.0 * weightKg + 6.25 * heightCm - 5.0 * age - 161.0
        }
    }

    fun tdee(bmr: Double, activity: ActivityLevel): Double =\n        if (bmr.isFinite() && bmr > 0.0) bmr * activity.factor else 0.0

    data class Goals(
        val maintenance: Double,
        val deficit15: Double,
        val deficit20: Double,
        val surplus10: Double,
        val surplus15: Double,
        val proteinGramsPerKgMin: Double,
        val proteinGramsPerKgMax: Double,
    )

    /**
     * Metas calóricas y rango de proteína diaria (g/kg de peso corporal).
     * @param goal "cut" | "maintain" | "bulk" — ajusta la proteína sugerida.
     */
    fun goals(tdee: Double, weightKg: Double, goal: String): Goals {
        require(tdee.isFinite() && tdee > 0.0 && weightKg.isFinite() && weightKg > 0.0)\n        val (pMin, pMax) = when (goal) {
            "cut" -> 2.0 to 2.2
            "bulk" -> 1.8 to 2.0
            else -> 1.6 to 1.8
        }
        return Goals(
            maintenance = tdee,
            deficit15 = tdee * 0.85,
            deficit20 = tdee * 0.80,
            surplus10 = tdee * 1.10,
            surplus15 = tdee * 1.15,
            proteinGramsPerKgMin = weightKg * pMin,
            proteinGramsPerKgMax = weightKg * pMax,
        )
    }
}
