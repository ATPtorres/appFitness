package com.tapelog.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseCategoryTest {

    @Test
    fun catalogHasStableUniqueIdsAndVisibleNames() {
        assertEquals(2, ExerciseCategory.entries.size)
        assertEquals(2, ExerciseCategory.entries.map { it.name }.toSet().size)
        assertEquals(2, ExerciseCategory.entries.map { it.displayName }.toSet().size)
        assertEquals("GYM", ExerciseCategory.GYM.name)
        assertEquals("Gimnasio", ExerciseCategory.GYM.displayName)
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.DEFAULT)
    }

    @Test
    fun storageAcceptsIdsNamesAndLegacyAliases() {
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.fromStorage("GYM"))
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.fromStorage("Gimnasio"))
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.fromStorage(" gimnasio "))
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.fromStorage("gym"))
        assertEquals(ExerciseCategory.BODYWEIGHT, ExerciseCategory.fromStorage("BODYWEIGHT"))
        assertEquals(ExerciseCategory.BODYWEIGHT, ExerciseCategory.fromStorage("Calistenia"))
        assertEquals(ExerciseCategory.BODYWEIGHT, ExerciseCategory.fromStorage("Calistenia / peso corporal"))
        assertEquals(ExerciseCategory.BODYWEIGHT, ExerciseCategory.fromStorage("Peso corporal"))
        assertNull(ExerciseCategory.fromStorage(""))
        assertNull(ExerciseCategory.fromStorage("Crossfit"))
    }

    @Test
    fun legacyFallbackNeverLosesExercises() {
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.fromLegacy(null))
        assertEquals(ExerciseCategory.GYM, ExerciseCategory.fromLegacy("texto libre"))
        assertEquals(ExerciseCategory.BODYWEIGHT, ExerciseCategory.fromLegacy("BODYWEIGHT"))
        assertTrue(ExerciseCategory.entries.all { it.displayName.isNotBlank() })
    }
}
