package com.tapelog.app.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Valida la migración 9 → 10 (fase 2):
 * - ejercicios guardan músculos secundarios;
 * - series guardan fallo y dropsets sin perder datos;
 * - se crean carpetas de rutinas y la rutina admite folderId.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutPhase2MigrationTest {

    @Test
    fun migrationAddsSecondaryMusclesFailureDropsAndFolders() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV9Schema(db)
                        db.execSQL(
                            "INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit) " +
                                "VALUES (1, 'Press banca', 'CHEST', '', 0, 1000, 'KG')"
                        )
                        db.execSQL(
                            "INSERT INTO workout_sets(id, workoutExerciseId, setNumber, weightKg, repetitions, rir, isCompleted, completedAt, setType, trackingType, durationSeconds) " +
                                "VALUES (1, 1, 1, 80.0, 8, 1.0, 1, 2000, 'EFFECTIVE', 'REPS', NULL)"
                        )
                        db.execSQL(
                            "INSERT INTO workout_routines(id, name, notes, createdAt, updatedAt) " +
                                "VALUES (1, 'Torso', '', 1000, 1000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                TapelogDatabase.MIGRATION_9_10.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            val exerciseColumns = columnDefaults(db, "workout_exercises")
            assertEquals("''", exerciseColumns["secondaryMuscles"])

            val setColumns = columnDefaults(db, "workout_sets")
            assertEquals("0", setColumns["isFailure"])
            assertEquals("''", setColumns["dropsCsv"])

            db.query("SELECT secondaryMuscles FROM workout_exercises WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("", cursor.getString(0))
            }
            db.query("SELECT isFailure, dropsCsv, weightKg, repetitions FROM workout_sets WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
                assertEquals("", cursor.getString(1))
                assertEquals(80.0, cursor.getDouble(2), 0.0001)
                assertEquals(8, cursor.getInt(3))
            }

            val folderColumns = columnDefaults(db, "routine_folders")
            assertTrue(folderColumns.containsKey("name"))
            assertTrue(folderColumns.containsKey("createdAt"))

            val routineColumns = columnDefaults(db, "workout_routines")
            assertTrue(routineColumns.containsKey("folderId"))

            db.execSQL("INSERT INTO routine_folders(id, name, createdAt, updatedAt) VALUES (1, 'Fuerza', 1000, 1000)")
            db.execSQL("UPDATE workout_routines SET folderId = 1 WHERE id = 1")
            db.query("SELECT folderId FROM workout_routines WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
            }
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private fun columnDefaults(db: SupportSQLiteDatabase, table: String): Map<String, String?> {
        val columns = mutableMapOf<String, String?>()
        db.query("PRAGMA table_info($table)").use { cursor ->
            while (cursor.moveToNext()) {
                columns[cursor.getString(1)] = cursor.getString(4)
            }
        }
        return columns
    }

    private fun createV9Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE workout_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, primaryMuscle TEXT, " +
                "notes TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                "preferredUnit TEXT NOT NULL DEFAULT 'KG')"
        )
        db.execSQL(
            "CREATE TABLE workout_sets (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, workoutExerciseId INTEGER NOT NULL, " +
                "setNumber INTEGER NOT NULL, weightKg REAL, repetitions INTEGER, rir REAL, " +
                "isCompleted INTEGER NOT NULL, completedAt INTEGER, " +
                "setType TEXT NOT NULL DEFAULT 'EFFECTIVE', trackingType TEXT NOT NULL DEFAULT 'REPS', durationSeconds INTEGER)"
        )
        db.execSQL(
            "CREATE TABLE workout_routines (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, notes TEXT NOT NULL, " +
                "createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
        )
    }

    private companion object {
        const val DB_NAME = "migration_9_10_test.db"
    }
}
