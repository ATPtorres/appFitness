package com.tapelog.app.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FfmiRankTest {

    @Test
    fun levelBoundariesMatchNaturalRanking() {
        assertEquals("Novato", FfmiRank.levelOf(17.9)?.label)
        assertEquals("Intermedio", FfmiRank.levelOf(18.0)?.label)
        assertEquals("Intermedio", FfmiRank.levelOf(19.99)?.label)
        assertEquals("Avanzado", FfmiRank.levelOf(20.0)?.label)
        assertEquals("Elite Natural", FfmiRank.levelOf(22.0)?.label)
        assertEquals("Excepcional", FfmiRank.levelOf(24.0)?.label)
        assertEquals("Extremadamente raro", FfmiRank.levelOf(25.0)?.label)
        assertEquals("Extremadamente raro", FfmiRank.levelOf(31.0)?.label)
    }

    @Test
    fun invalidValuesHaveNoLevel() {
        assertNull(FfmiRank.levelOf(null))
        assertNull(FfmiRank.levelOf(0.0))
        assertNull(FfmiRank.levelOf(-3.0))
        assertNull(FfmiRank.levelOf(Double.NaN))
        assertNull(FfmiRank.levelOf(Double.POSITIVE_INFINITY))
    }

    @Test
    fun fractionIsClampedToVisualScale() {
        assertEquals(0f, FfmiRank.fraction(14.0), 0.0001f)
        assertEquals(1f, FfmiRank.fraction(30.0), 0.0001f)
        assertEquals(0f, FfmiRank.fraction(10.0), 0.0001f)
        assertEquals(1f, FfmiRank.fraction(40.0), 0.0001f)
        assertEquals(0.5f, FfmiRank.fraction(22.0), 0.0001f)
    }

    @Test
    fun nextLevelAdvancesUntilTop() {
        assertEquals("Intermedio", FfmiRank.nextLevel(17.0)?.label)
        assertEquals("Excepcional", FfmiRank.nextLevel(22.5)?.label)
        assertNull(FfmiRank.nextLevel(26.0))
    }
}
