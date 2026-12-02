package com.tapelog.app.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecompositionTest {

    @Test
    fun snapshotRejectsMissingOrOutOfRangeValues() {
        assertNull(RecompositionAnalyzer.snapshot(null, 15.0))
        assertNull(RecompositionAnalyzer.snapshot(80.0, null))
        assertNull(RecompositionAnalyzer.snapshot(10.0, 15.0))
        assertNull(RecompositionAnalyzer.snapshot(80.0, 101.0))
        assertNull(RecompositionAnalyzer.snapshot(Double.NaN, 15.0))
    }

    @Test
    fun snapshotComputesFatAndLeanMass() {
        val snapshot = RecompositionAnalyzer.snapshot(80.0, 25.0)!!
        assertEquals(20.0, snapshot.fatMassKg, 0.0001)
        assertEquals(60.0, snapshot.leanMassKg, 0.0001)
    }

    @Test
    fun analyzeDetectsSuccessfulRecomposition() {
        val start = RecompositionAnalyzer.snapshot(80.0, 20.0)!!
        val current = RecompositionAnalyzer.snapshot(78.0, 15.0)!!
        val result = RecompositionAnalyzer.analyze(start, current)!!

        assertEquals(-4.3, result.fatChangeKg, 0.0001)
        assertEquals(2.3, result.leanChangeKg, 0.0001)
        assertEquals(4.3, result.fatLostKg, 0.0001)
        assertEquals(0.0, result.fatGainedKg, 0.0001)
        assertEquals(2.3, result.leanGainedKg, 0.0001)
        assertEquals(0.0, result.leanLostKg, 0.0001)
        assertTrue(result.isRecomposition)
        assertTrue(result.isImproved)
    }

    @Test
    fun analyzeDetectsMuscleLoss() {
        val start = RecompositionAnalyzer.snapshot(80.0, 20.0)!!
        val current = RecompositionAnalyzer.snapshot(82.0, 25.0)!!
        val result = RecompositionAnalyzer.analyze(start, current)!!

        assertEquals(4.5, result.fatChangeKg, 0.0001)
        assertEquals(-2.5, result.leanChangeKg, 0.0001)
        assertEquals(4.5, result.fatGainedKg, 0.0001)
        assertEquals(2.5, result.leanLostKg, 0.0001)
        assertFalse(result.isRecomposition)
        assertFalse(result.isImproved)
    }

    @Test
    fun analyzeRequiresBothSnapshots() {
        val snapshot = RecompositionAnalyzer.snapshot(80.0, 20.0)!!
        assertNull(RecompositionAnalyzer.analyze(null, snapshot))
        assertNull(RecompositionAnalyzer.analyze(snapshot, null))
    }
}
