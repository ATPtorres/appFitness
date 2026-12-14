package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.ExerciseEntity
import com.tapelog.app.data.local.TapelogDatabase
import com.tapelog.app.domain.DEFAULT_EXERCISES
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
