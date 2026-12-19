package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.domain.DEFAULT_EXERCISES
import com.tapelog.app.domain.MAX_EXERCISE_DESCRIPTION_LENGTH
import com.tapelog.app.domain.model.ExerciseCategory
import com.tapelog.app.domain.model.MuscleGroup
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Valida el catálogo de fábrica y su siembra al arrancar:
 * - solo se inserta si la tabla está vacía,
 * - es idempotente,
 * - no vuelve a sembrar aunque el usuario archive todo su catálogo,
 * - y las filas cumplen los mismos requisitos que `createExercise`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DefaultCatalogSeedTest {

    @Test
    fun catalogIsValidForTheDatabase() {
        assertEquals(103, DEFAULT_EXERCISES.size)

        val names = DEFAULT_EXERCISES.map { it.name }
        assertTrue("Nombres en blanco", names.all { it.isNotBlank() })
        assertTrue("Nombre de más de 80 caracteres", names.all { it.length <= 80 })
        assertEquals("Nombres duplicados", names.size, names.toSet().size)

        DEFAULT_EXERCISES.forEach { seed ->
            assertTrue("Secundario duplicado en «${seed.name}»", seed.secondary.none { it == seed.primary })
            assertEquals("Secundario repetido en «${seed.name}»", seed.secondary.size, seed.secondary.toSet().size)
            assertTrue("Categoría inválida en «${seed.name}»", seed.category in ExerciseCategory.entries)
        }

        assertTrue("Falta la categoría Gimnasio", DEFAULT_EXERCISES.any { it.category == ExerciseCategory.GYM })
        assertTrue("Falta la categoría Calistenia", DEFAULT_EXERCISES.any { it.category == ExerciseCategory.BODYWEIGHT })
        assertTrue("Falta el grupo ABDOMEN", DEFAULT_EXERCISES.any { it.primary == MuscleGroup.ABDOMEN })
        assertTrue("Falta el grupo LOWER_BACK", DEFAULT_EXERCISES.any { it.primary == MuscleGroup.LOWER_BACK })
        assertTrue("Falta el grupo SOLEUS", DEFAULT_EXERCISES.any { it.primary == MuscleGroup.SOLEUS })
        assertTrue("Falta el grupo ABDUCTORS", DEFAULT_EXERCISES.any { it.primary == MuscleGroup.ABDUCTORS })
    }

    @Test
    fun everyExerciseHasASpecificDescriptionWithRequiredSections() {
        val descriptions = DEFAULT_EXERCISES.map { it.description }
        assertTrue("Descripción vacía", descriptions.all { it.isNotBlank() })
        assertTrue("Descripción demasiado larga", descriptions.all { it.length <= MAX_EXERCISE_DESCRIPTION_LENGTH })
        assertTrue("Descripciones repetidas", descriptions.size == descriptions.toSet().size)
        DEFAULT_EXERCISES.forEach { seed ->
            val description = seed.description
            assertTrue("Falta materiales en «${seed.name}»", description.contains("A. MATERIALES NECESARIOS"))
            assertTrue("Falta ejecución en «${seed.name}»", description.contains("B. EJECUCIÓN CORRECTA"))
            assertTrue("Falta registro del peso en «${seed.name}»", description.contains("C. REGISTRO DEL PESO"))
            assertTrue("Falta indicación kg/lb en «${seed.name}»", description.contains("kg"))
            assertTrue("Falta indicación kg/lb en «${seed.name}»", description.lowercase().contains("lb"))
        }
        // El texto debe ser específico de cada ejercicio, no una plantilla mecánica.
        val materialsLines = DEFAULT_EXERCISES.map { seed ->
            seed.description.lines().firstOrNull { it.contains("Imprescindible:") }.orEmpty()
        }
        assertTrue(
            "Demasiadas descripciones comparten la misma línea de materiales",
            materialsLines.filter { it.isNotBlank() }.toSet().size >= 45,
        )
    }

    @Test
    fun catalogCorrectsMuscleClassificationsWithNewGroups() {
        fun seed(name: String) = DEFAULT_EXERCISES.first { it.name == name }
        seed("Peso muerto convencional con barra").let {
            assertEquals(MuscleGroup.LOWER_BACK, it.primary)
            assertTrue(MuscleGroup.HAMSTRINGS in it.secondary)
            assertTrue(MuscleGroup.GLUTES in it.secondary)
        }
        seed("Abducción de cadera sentado en máquina").let {
            assertEquals(MuscleGroup.ABDUCTORS, it.primary)
            assertEquals(listOf(MuscleGroup.GLUTES), it.secondary)
        }
        seed("Elevación de gemelos sentado en máquina").let {
            assertEquals(MuscleGroup.SOLEUS, it.primary)
            assertEquals(listOf(MuscleGroup.CALVES), it.secondary)
        }
        seed("Elevación de gemelos de pie en máquina").let {
            assertEquals(MuscleGroup.CALVES, it.primary)
            assertEquals(listOf(MuscleGroup.SOLEUS), it.secondary)
        }
        seed("Extensión de tríceps en polea con cuerda").let {
            assertEquals(MuscleGroup.TRICEPS, it.primary)
            assertTrue(it.secondary.isEmpty())
        }
        seed("Extensiones de tríceps en barra baja").let {
            assertEquals(MuscleGroup.TRICEPS, it.primary)
            assertTrue(it.secondary.isEmpty())
        }
        seed("Plancha lateral").let {
            assertTrue(MuscleGroup.ABDUCTORS in it.secondary)
        }
        seed("Peso muerto rumano con barra").let {
            assertEquals(MuscleGroup.HAMSTRINGS, it.primary)
            assertTrue(MuscleGroup.LOWER_BACK in it.secondary)
            assertTrue(MuscleGroup.UPPER_BACK !in it.secondary)
        }
    }

    @Test
    fun catalogUsesTheRightPrimaryMuscleForEachMovementPattern() {
        DEFAULT_EXERCISES.forEach { seed ->
            val expected = expectedPrimaryFor(seed.name)
            if (expected != null) {
                assertEquals("Músculo principal de «${seed.name}»", expected, seed.primary)
            }
        }
        // La regla tiene que cubrir algo: si no, el test no estaría verificando nada.
        assertTrue(
            "Faltan ejercicios clasificados por patrón de movimiento",
            DEFAULT_EXERCISES.count { expectedPrimaryFor(it.name) != null } >= 25,
        )
    }

    /**
     * Reglas por patrón de movimiento:
     * - tirón vertical → dorsal, tirón horizontal → espalda alta,
     * - empuje horizontal → pecho, empuje vertical → hombro anterior.
     * Las variantes con foco en otro músculo (agarre cerrado, «Remo al mentón»,
     * fondos de tríceps) quedan fuera a propósito.
     */
    private fun expectedPrimaryFor(name: String): MuscleGroup? = when {
        name.startsWith("Jalón al pecho") || name.startsWith("Dominadas") || name.startsWith("Pull-over") ->
            MuscleGroup.LATS

        name.startsWith("Remo ") && !name.startsWith("Remo al mentón") ->
            MuscleGroup.UPPER_BACK

        (name.startsWith("Press banca") && !name.startsWith("Press banca agarre cerrado")) ||
            name.startsWith("Flexiones") ||
            name.startsWith("Aperturas") ||
            name.startsWith("Cruces") ||
            name.startsWith("Fondos en paralelas") ->
            MuscleGroup.CHEST

        name.startsWith("Press militar") ||
            name.startsWith("Press de hombros") ||
            name.startsWith("Pike push-ups") ->
            MuscleGroup.FRONT_DELTS

        else -> null
    }

    @Test
    fun seedsWhenTableIsEmptyAndIsIdempotent() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repository = WorkoutRepository(db.workoutDao(), db, context)
                val dao = db.workoutDao()

                repository.ensureDefaultCatalog()
                val seeded = dao.allExercises()
                assertEquals(DEFAULT_EXERCISES.size, seeded.size)
                assertEquals(ExerciseCategory.GYM, seeded.first { it.name == "Press banca plano con barra" }.exerciseCategory)
                assertEquals(ExerciseCategory.BODYWEIGHT, seeded.first { it.name == "Dominadas pronas" }.exerciseCategory)
                assertTrue(seeded.all { it.description.isNotBlank() })
                assertEquals(
                    MuscleGroup.LOWER_BACK,
                    seeded.first { it.name == "Peso muerto convencional con barra" }.muscleGroup,
                )
                assertEquals(
                    MuscleGroup.ABDUCTORS,
                    seeded.first { it.name == "Abducción de cadera sentado en máquina" }.muscleGroup,
                )
                assertEquals(
                    MuscleGroup.SOLEUS,
                    seeded.first { it.name == "Elevación de gemelos sentado en máquina" }.muscleGroup,
                )
                assertEquals(
                    DEFAULT_EXERCISES.first { it.name == "Peso muerto convencional con barra" }.description,
                    seeded.first { it.name == "Peso muerto convencional con barra" }.description,
                )
                // El tirón vertical se contabiliza como dorsal, no como espalda alta.
                assertEquals(MuscleGroup.LATS, seeded.first { it.name == "Dominadas pronas" }.muscleGroup)
                assertEquals(MuscleGroup.LATS, seeded.first { it.name == "Dominadas supinas (chin-ups)" }.muscleGroup)
                assertEquals(MuscleGroup.LATS, seeded.first { it.name == "Dominadas neutras" }.muscleGroup)
                assertEquals(
                    MuscleGroup.ABDOMEN,
                    seeded.first { it.name == "Plancha abdominal frontal (plank)" }.muscleGroup,
                )
                assertEquals(
                    listOf(MuscleGroup.FRONT_DELTS, MuscleGroup.GLUTES),
                    seeded.first { it.name == "Plancha abdominal frontal (plank)" }.secondaryMuscleGroups,
                )

                // Segunda llamada: no duplica.
                repository.ensureDefaultCatalog()
                assertEquals(DEFAULT_EXERCISES.size, dao.allExercises().size)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun skipsSeedingWhenTableAlreadyHasExercises() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val dao = db.workoutDao()
                val repository = WorkoutRepository(dao, db, context)
                dao.insertExercise(ExerciseEntity(name = "Mi ejercicio"))

                repository.ensureDefaultCatalog()

                val exercises = dao.allExercises()
                assertEquals(1, exercises.size)
                assertEquals("Mi ejercicio", exercises.single().name)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun doesNotReseedAfterArchivingEverything() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val dao = db.workoutDao()
                val repository = WorkoutRepository(dao, db, context)
                repository.ensureDefaultCatalog()
                dao.allExercises().forEach { dao.updateExercise(it.copy(isArchived = true)) }

                repository.ensureDefaultCatalog()

                assertEquals(DEFAULT_EXERCISES.size, dao.allExercises().size)
                assertTrue(dao.allExercises().all { it.isArchived })
            } finally {
                db.close()
            }
        }
    }
}
