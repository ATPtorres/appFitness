package com.tapelog.app.domain.calc

import com.tapelog.app.domain.model.ActivityLevel
import com.tapelog.app.domain.model.Sex
import com.tapelog.app.domain.model.WeightUnit
import org.junit.Assert.*
import org.junit.Test

class CalculationTest {

    @Test
    fun navyMethodRejectsInvalidMeasurementsAndReturnsPlausibleResult() {
        val result = NavyBodyFat.male(85.0, 38.0, 178.0)
        assertNotNull(result)
        assertTrue(result!! in 0.0..100.0)
        assertNull(NavyBodyFat.male(30.0, 40.0, 178.0))
        assertNull(NavyBodyFat.female(80.0, 95.0, 35.0, 0.0))
    }

    @Test
    fun bodyCompositionKeepsMassesConsistent() {
        val result = BodyComposition.compute(80.0, 20.0, 180.0)
        assertEquals(16.0, result.fatMassKg, 0.0001)
        assertEquals(64.0, result.ffmKg, 0.0001)
        assertEquals(64.0 / 3.24, result.ffmiRaw, 0.0001)
    }

    @Test
    fun oneRmUsesBothFormulasWithinTheirRanges() {
        assertEquals(100.0, OneRm.epley(100.0, 1), 0.0001)
        assertEquals(112.5, OneRm.brzycki(100.0, 5)!!, 0.0001)
        assertNull(OneRm.brzycki(100.0, 13))
        assertTrue(OneRm.estimate(100.0, 5) > 100.0)
        assertEquals(0.0, OneRm.epley(-5.0, 5), 0.0001)
    }

    @Test
    fun plateCalculatorFindsExactCombination() {
        val result = PlateCalculator.plan(100.0, 20.0, listOf(25.0, 20.0, 15.0, 10.0, 5.0))
        assertEquals(100.0, result.achievedTotal, 0.0001)
        assertEquals(2, result.items.single { it.plateWeight == 20.0 }.perSide)
    }

    @Test
    fun weeklyRateRejectsReverseOrSameDates() {
        assertNull(Indices.weeklyRate(2_000L, 1_000L, 80.0, 79.0))
        assertNull(Indices.weeklyRate(1_000L, 1_000L, 80.0, 79.0))
        val rate = Indices.weeklyRate(0L, 7L * 86_400_000L, 80.0, 79.0)
        assertEquals(-1.0, rate!!.perWeek, 0.0001)
    }

    @Test
    fun calorieFormulaRejectsOutOfRangeInputs() {
        assertNull(CalorieCalc.bmrMifflin(Sex.MALE, 0.0, 180.0, 25))
        assertNull(CalorieCalc.bmrMifflin(Sex.MALE, 80.0, 180.0, 0))
        val bmr = CalorieCalc.bmrMifflin(Sex.MALE, 80.0, 180.0, 25)!!
        assertTrue(CalorieCalc.tdee(bmr, ActivityLevel.MODERATE) > bmr)
        assertEquals(176.0, CalorieCalc.goals(2000.0, 80.0, "cut").proteinGramsPerKgMin, 0.0001)
    }
}
