package com.tapelog.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleGroupTest {

    @Test
    fun catalogHasStableUniqueIdsAndVisibleNames() {
        assertEquals(20, MuscleGroup.entries.size)
        assertEquals(20, MuscleGroup.entries.map { it.name }.toSet().size)
        assertEquals(20, MuscleGroup.entries.map { it.displayName }.toSet().size)
        assertEquals("CHEST", MuscleGroup.CHEST.name)
        assertEquals("Pecho", MuscleGroup.CHEST.displayName)
        assertEquals("Abdomen", MuscleGroup.ABDOMEN.displayName)
    }

    @Test
    fun storageAcceptsIdsAndLegacySpanishNames() {
        assertEquals(MuscleGroup.CHEST, MuscleGroup.fromStorage("CHEST"))
        assertEquals(MuscleGroup.CHEST, MuscleGroup.fromStorage("Pecho"))
        assertEquals(MuscleGroup.CHEST, MuscleGroup.fromStorage(" pecho "))
        assertEquals(MuscleGroup.TRICEPS, MuscleGroup.fromStorage("Tríceps"))
        assertEquals(MuscleGroup.QUADS, MuscleGroup.fromStorage("Piernas"))
        assertEquals(MuscleGroup.ABDOMEN, MuscleGroup.fromStorage("Abdomen"))
        assertEquals(MuscleGroup.UPPER_BACK, MuscleGroup.fromStorage("Espalda alta"))
        assertNull(MuscleGroup.fromStorage(""))
        assertNull(MuscleGroup.fromStorage("grupo inventado"))
    }

    @Test
    fun legacyFallbackNeverLosesExercises() {
        assertEquals(MuscleGroup.UPPER_BACK, MuscleGroup.fromLegacy(null))
        assertEquals(MuscleGroup.UPPER_BACK, MuscleGroup.fromLegacy("texto libre"))
        assertEquals(MuscleGroup.BICEPS, MuscleGroup.fromLegacy("Bíceps"))
        assertTrue(MuscleGroup.entries.all { it.color != 0L })
    }
}
