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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Sincronización del catálogo de fábrica sobre una instalación existente (v13):
 * - rellena descripciones vacías y corrige clasificaciones solo si siguen siendo las de fábrica,
 * - respeta cambios del usuario, archivados, notas, unidad y ejercicios personalizados,
 * - es idempotente y no duplica filas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CatalogSyncTest {

    private fun withDatabase(block: suspend (TapelogDatabase, WorkoutRepository) -> Unit) {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                block(db, WorkoutRepository(db.workoutDao(), db, context))
            } finally {
                db.close()
            }
        }
    }

    private fun v13Row(
        name: String,
        primary: MuscleGroup,
        secondary: List<MuscleGroup> = emptyList(),
        category: ExerciseCategory = ExerciseCategory.GYM,
        notes: String = "",
        archived: Boolean = false,
        unit: String = "KG",
    ) = ExerciseEntity(
        name = name,
        primaryMuscle = primary.name,
        secondaryMuscles = MuscleGroup.toCsv(secondary),
        category = category.name,
        notes = notes,
        isArchived = archived,
        preferredUnit = unit,
        description = "",
    )

    @Test
    fun existingFactoryRowsGetDescriptionsAndCorrectedClassifications() = withDatabase { db, repository ->
        val dao = db.workoutDao()
        val deadliftId = dao.insertExercise(
            v13Row(
                "Peso muerto convencional con barra",
                MuscleGroup.UPPER_BACK,
                listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.FOREARMS),
                notes = "mi nota",
                unit = "LB",
            )
        )
        val abductionId = dao.insertExercise(
            v13Row("Abducción de cadera sentado en máquina", MuscleGroup.GLUTES)
        )
        val seatedCalfId = dao.insertExercise(
            v13Row("Elevación de gemelos sentado en máquina", MuscleGroup.CALVES)
        )
        val tricepsId = dao.insertExercise(
            v13Row("Extensión de tríceps en polea con cuerda", MuscleGroup.TRICEPS, listOf(MuscleGroup.FRONT_DELTS))
        )
        val customId = dao.insertExercise(v13Row("Mi ejercicio inventado", MuscleGroup.CHEST, notes = "propio"))

        repository.ensureDefaultCatalog()

        val rows = dao.allExercises().associateBy { it.id }
        assertEquals(5, rows.size)

        val deadlift = rows.getValue(deadliftId)
        assertEquals(MuscleGroup.LOWER_BACK, deadlift.muscleGroup)
        assertEquals(
            listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.UPPER_BACK, MuscleGroup.FOREARMS),
            deadlift.secondaryMuscleGroups,
        )
        assertEquals("mi nota", deadlift.notes)
        assertEquals("LB", deadlift.preferredUnit)
        val deadliftDescription = deadlift.description
        assertTrue(deadliftDescription.isNotBlank())
        assertTrue(deadliftDescription.contains("A. MATERIALES NECESARIOS"))

        val abduction = rows.getValue(abductionId)
        assertEquals(MuscleGroup.ABDUCTORS, abduction.muscleGroup)
        assertEquals(listOf(MuscleGroup.GLUTES), abduction.secondaryMuscleGroups)
        assertTrue(abduction.description.isNotBlank())

        val seatedCalf = rows.getValue(seatedCalfId)
        assertEquals(MuscleGroup.SOLEUS, seatedCalf.muscleGroup)
        assertEquals(listOf(MuscleGroup.CALVES), seatedCalf.secondaryMuscleGroups)
        assertTrue(seatedCalf.description.isNotBlank())

        val triceps = rows.getValue(tricepsId)
        assertEquals(MuscleGroup.TRICEPS, triceps.muscleGroup)
        assertTrue(triceps.secondaryMuscleGroups.isEmpty())
        assertTrue(triceps.description.isNotBlank())

        val custom = rows.getValue(customId)
        assertEquals("Mi ejercicio inventado", custom.name)
        assertEquals("propio", custom.notes)
        assertEquals("", custom.description)
        assertEquals(MuscleGroup.CHEST, custom.muscleGroup)
        // No se siembran los 98 ejercicios que faltaban cuando ya había catálogo.
        assertFalse(rows.values.any { it.name == "Press banca plano con barra" })
    }

    @Test
    fun userCustomizationsArePreserved() = withDatabase { db, repository ->
        val dao = db.workoutDao()
        val customizedDescription = "Mi propia descripción de peso muerto"
        val deadliftId = dao.insertExercise(
            v13Row(
                "Peso muerto convencional con barra",
                MuscleGroup.GLUTES,
                listOf(MuscleGroup.HAMSTRINGS),
                category = ExerciseCategory.BODYWEIGHT,
            ).copy(description = customizedDescription)
        )
        val renamedId = dao.insertExercise(
            v13Row("Mi press banca", MuscleGroup.CHEST)
        )
        val renamedOriginallyDeadlift = dao.insertExercise(
            v13Row("Peso muerto convencional en casa", MuscleGroup.UPPER_BACK)
        )
        val partialId = dao.insertExercise(
            v13Row(
                "Remo inclinado con barra",
                MuscleGroup.CHEST, // el usuario lo reclasificó
                listOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS, MuscleGroup.FOREARMS), // sigue como fábrica
            )
        )

        repository.ensureDefaultCatalog()

        val rows = dao.allExercises().associateBy { it.id }
        val deadlift = rows.getValue(deadliftId)
        assertEquals(MuscleGroup.GLUTES, deadlift.muscleGroup)
        assertEquals(listOf(MuscleGroup.HAMSTRINGS), deadlift.secondaryMuscleGroups)
        assertEquals(ExerciseCategory.BODYWEIGHT, deadlift.exerciseCategory)
        assertEquals(customizedDescription, deadlift.description)

        assertEquals("Mi press banca", rows.getValue(renamedId).name)
        assertEquals("", rows.getValue(renamedId).description)
        assertEquals("Peso muerto convencional en casa", rows.getValue(renamedOriginallyDeadlift).name)
        assertEquals(MuscleGroup.UPPER_BACK, rows.getValue(renamedOriginallyDeadlift).muscleGroup)
        assertEquals("", rows.getValue(renamedOriginallyDeadlift).description)

        val partial = rows.getValue(partialId)
        assertEquals(MuscleGroup.CHEST, partial.muscleGroup)
        // Los secundarios siguen siendo los de fábrica, así que ahí sí se aplica la corrección.
        assertEquals(
            listOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS, MuscleGroup.FOREARMS, MuscleGroup.LOWER_BACK),
            partial.secondaryMuscleGroups,
        )
        assertTrue(partial.description.isNotBlank())
    }

    @Test
    fun archivedRowsStayArchivedAndSyncIsIdempotent() = withDatabase { db, repository ->
        val dao = db.workoutDao()
        val archivedId = dao.insertExercise(
            v13Row(
                "Abducción de cadera sentado en máquina",
                MuscleGroup.GLUTES,
                archived = true,
            )
        )
        dao.insertExercise(v13Row("Press banca plano con barra", MuscleGroup.CHEST, listOf(MuscleGroup.TRICEPS, MuscleGroup.FRONT_DELTS)))

        repository.ensureDefaultCatalog()
        val first = dao.allExercises().associateBy { it.id }
        assertEquals(2, first.size)

        val archived = first.getValue(archivedId)
        assertTrue(archived.isArchived)
        assertEquals(MuscleGroup.ABDUCTORS, archived.muscleGroup)
        assertTrue(archived.description.isNotBlank())

        repository.ensureDefaultCatalog()
        val second = dao.allExercises().associateBy { it.id }
        assertEquals(first, second)
        assertEquals(2, second.size)
        assertEquals(DEFAULT_EXERCISES.count { it.name == "Press banca plano con barra" }, 1)
    }

    @Test
    fun createAndUpdateExercisePersistTrimmedDescription() = withDatabase { db, repository ->
        val id = repository.createExercise(
            name = "Ejercicio personal",
            primaryMuscle = MuscleGroup.CHEST,
            description = "  Mi descripción personal  ",
        )
        val created = db.workoutDao().getExercise(id)!!
        assertEquals("Mi descripción personal", created.description)

        repository.updateExercise(
            exercise = created,
            name = created.name,
            primaryMuscle = MuscleGroup.CHEST,
            secondaryMuscles = emptyList(),
            preferredUnit = "KG",
            category = ExerciseCategory.GYM,
            description = "  Descripción actualizada  ",
        )
        assertEquals("Descripción actualizada", db.workoutDao().getExercise(id)!!.description)
    }
}
