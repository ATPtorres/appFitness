package com.tapelog.app.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManifestTest {

    @Test
    fun backupManifestRoundTripsRecordsAndPhotoReferences() {
        val original = BackupDto(
            version = 1,
            exportedAt = 123456L,
            records = listOf(
                RecordDto(
                    id = 7L,
                    timestamp = 123000L,
                    weightKg = 80.5,
                    bodyFatPctManual = 15.0,
                    squat1rmKg = 120.0,
                ),
            ),
            photos = listOf(PhotoDto(recordId = 7L, fileName = "progress.jpg", createdAt = 123100L)),
        )
        val json = Json { ignoreUnknownKeys = true }
        val encoded = json.encodeToString(BackupDto.serializer(), original)
        val decoded = json.decodeFromString(BackupDto.serializer(), encoded)

        assertEquals(original.version, decoded.version)
        assertEquals(original.records, decoded.records)
        assertEquals(original.photos, decoded.photos)
        assertEquals("UNKNOWN", decoded.photos.single().photoType)
    }
    @Test
    fun versionFourBackupRoundTripsWorkoutData() {
        val original = BackupDto(
            version = 4,
            exportedAt = 123456L,
            records = emptyList(),
            photos = emptyList(),
            exercises = listOf(ExerciseDto(1L, "Press banca", "Pecho", createdAt = 50L)),
            workoutSessions = listOf(WorkoutSessionDto(2L, 100L, status = "ACTIVE", unit = "KG", totalPausedMillis = 2500L, restEndAt = 190000L)),
            sessionExercises = listOf(WorkoutExerciseDto(3L, 2L, 1L, 0, restSeconds = 120)),
            workoutSets = listOf(WorkoutSetDto(4L, 3L, 1, 60.0, 10, 2.0, true, 150L, "WARMUP")),
            workoutRoutines = listOf(WorkoutRoutineDto(5L, "Torso", createdAt = 10L, updatedAt = 20L)),
            routineExercises = listOf(WorkoutRoutineExerciseDto(6L, 5L, 1L, 0, 3, "8-12", 50.0, 90)),
        )
        val json = Json { ignoreUnknownKeys = true }
        val encoded = json.encodeToString(BackupDto.serializer(), original)
        val decoded = json.decodeFromString(BackupDto.serializer(), encoded)

        assertEquals(4, decoded.version)
        assertEquals(original.exercises, decoded.exercises)
        assertEquals(original.workoutSessions, decoded.workoutSessions)
        assertEquals(original.sessionExercises, decoded.sessionExercises)
        assertEquals(original.workoutSets, decoded.workoutSets)
        assertEquals(original.workoutRoutines, decoded.workoutRoutines)
        assertEquals(original.routineExercises, decoded.routineExercises)
    }

    @Test
    fun versionFiveBackupRoundTripsPhotoTypesAndStrengthRecords() {
        val original = BackupDto(
            version = 5,
            exportedAt = 123456L,
            records = listOf(RecordDto(id = 1L, timestamp = 100L, weightKg = 80.0)),
            photos = listOf(
                PhotoDto(recordId = 1L, fileName = "front.jpg", createdAt = 110L, photoType = "FRONT"),
            ),
            strengthRecords = listOf(
                StrengthRecordDto(id = 2L, timestamp = 120L, squat1rmKg = 120.0, bench1rmKg = 90.0, deadlift1rmKg = 150.0),
            ),
        )
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(BackupDto.serializer(), json.encodeToString(BackupDto.serializer(), original))

        assertEquals(5, decoded.version)
        assertEquals("FRONT", decoded.photos.single().photoType)
        assertEquals(1, decoded.strengthRecords.size)
        assertEquals(360.0, decoded.strengthRecords.single().squat1rmKg!! + decoded.strengthRecords.single().bench1rmKg!! + decoded.strengthRecords.single().deadlift1rmKg!!, 0.0001)
    }

    @Test
    fun legacyBackupWithoutStrengthRecordsKeepsLiftsInRecord() {
        val json = Json { ignoreUnknownKeys = true }
        val legacy = """
            {
              "version": 3,
              "exportedAt": 1000,
              "records": [{"id": 1, "timestamp": 900, "weightKg": 80.0, "bench1rmKg": 90.0, "squat1rmKg": 110.0, "deadlift1rmKg": 140.0}],
              "photos": []
            }
        """.trimIndent()
        val decoded = json.decodeFromString(BackupDto.serializer(), legacy)

        assertEquals(3, decoded.version)
        assertTrue(decoded.strengthRecords.isEmpty())
        assertEquals(90.0, decoded.records.single().bench1rmKg!!, 0.0001)
    }

    @Test
    fun versionSixBackupRoundTripsPerExerciseUnits() {
        val original = BackupDto(
            version = 6,
            exportedAt = 123456L,
            records = emptyList(),
            photos = emptyList(),
            exercises = listOf(ExerciseDto(1L, "Press banca", "CHEST", createdAt = 50L, preferredUnit = "LB")),
            workoutSessions = emptyList(),
            sessionExercises = listOf(
                WorkoutExerciseDto(2L, 3L, 1L, 0, restSeconds = 120, unit = "LB"),
            ),
            workoutSets = listOf(WorkoutSetDto(3L, 2L, 1, 100.0, 8, 2.0, true, 150L)),
        )
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(BackupDto.serializer(), json.encodeToString(BackupDto.serializer(), original))

        assertEquals(6, decoded.version)
        assertEquals("LB", decoded.exercises.single().preferredUnit)
        assertEquals("LB", decoded.sessionExercises.single().unit)
        assertEquals(2.0, decoded.workoutSets.single().rir!!, 0.0001)
    }

    @Test
    fun versionNineBackupRoundTripsExerciseCategories() {
        val original = BackupDto(
            version = 9,
            exportedAt = 123456L,
            records = emptyList(),
            photos = emptyList(),
            exercises = listOf(
                ExerciseDto(1L, "Press banca", "CHEST", createdAt = 50L, category = "GYM"),
                ExerciseDto(2L, "Dominadas pronas", "UPPER_BACK", createdAt = 60L, category = "BODYWEIGHT"),
            ),
        )
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(BackupDto.serializer(), json.encodeToString(BackupDto.serializer(), original))

        assertEquals(9, decoded.version)
        assertEquals(listOf("GYM", "BODYWEIGHT"), decoded.exercises.map { it.category })
    }

    @Test
    fun legacyBackupWithoutCategoryFallsBackToGym() {
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(
            BackupDto.serializer(),
            """
            {"version":8,"exportedAt":1,"records":[],"photos":[],
             "exercises":[{"id":1,"name":"Press banca","primaryMuscle":"CHEST","createdAt":50}]}
            """.trimIndent(),
        )

        assertEquals(8, decoded.version)
        assertEquals("GYM", decoded.exercises.single().category)
        assertEquals("", decoded.exercises.single().description)
    }

    @Test
    fun backupRoundTripsExerciseDescriptions() {
        val original = BackupDto(
            exportedAt = 123456L,
            records = emptyList(),
            photos = emptyList(),
            exercises = listOf(
                ExerciseDto(
                    id = 1L,
                    name = "Press banca",
                    primaryMuscle = "CHEST",
                    createdAt = 50L,
                    description = "A. MATERIALES NECESARIOS\n- Banco y barra.\nB. EJECUCIÓN CORRECTA\n- Baja controlado.\nC. REGISTRO DEL PESO\n- Peso total de la barra en kg o lb.",
                ),
            ),
        )
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(BackupDto.serializer(), json.encodeToString(BackupDto.serializer(), original))

        assertEquals(original.exercises.single().description, decoded.exercises.single().description)
    }

    @Test
    fun legacyBackupWithoutDescriptionFallsBackToEmpty() {
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString(
            BackupDto.serializer(),
            """
            {"version":9,"exportedAt":1,"records":[],"photos":[],
             "exercises":[{"id":1,"name":"Press banca","primaryMuscle":"CHEST","createdAt":50,"category":"GYM"}]}
            """.trimIndent(),
        )

        assertEquals("", decoded.exercises.single().description)
    }

}
