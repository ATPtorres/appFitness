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
 * Valida la migración 10 → 11 sobre una base v10 creada a mano.
 * - Añade `workout_exercises.category NOT NULL DEFAULT 'GYM'`.
 * - Los ejercicios existentes reciben `GYM` sin tocar sus datos.
 * - Las tablas hijas (ejercicios de sesión) conservan sus filas y sus claves foráneas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExerciseCategoryMigrationTest {

    @Test
    fun migrationAddsCategoryDefaultingExistingExercisesToGym() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV10Schema(db)
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles) VALUES (1, 'Press banca', 'CHEST', '', 0, 10, 'KG', '')")
                        db.execSQL("INSERT INTO workout_exercises(id, name, primaryMuscle, notes, isArchived, createdAt, preferredUnit, secondaryMuscles) VALUES (2, 'Plancha', 'ABDOMEN', '', 1, 20, 'LB', 'FRONT_DELTS,GLUTES')")
                        db.execSQL("INSERT INTO workout_sessions(id, startedAt, endedAt, status, unit, notes) VALUES (1, 100, 200, 'COMPLETED', 'KG', '')")
                        db.execSQL("INSERT INTO session_exercises(id, sessionId, exerciseId, orderIndex, notes, supersetGroupId, restSeconds, unit) VALUES (1, 1, 1, 0, '', NULL, 90, 'KG')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            db.execSQL("PRAGMA foreign_keys = ON")
            db.beginTransaction()
            try {
                TapelogDatabase.MIGRATION_10_11.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            // La columna existe, es NOT NULL y su default coincide con el de Room ('GYM').
            var notNull = -1
            var defaultValue: String? = null
            db.query("PRAGMA table_info(workout_exercises)").use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "category") {
                        notNull = cursor.getInt(3)
                        defaultValue = if (cursor.isNull(4)) null else cursor.getString(4)
                    }
                }
            }
            assertEquals(1, notNull)
            assertEquals("'GYM'", defaultValue)

            // Los ejercicios existentes quedan como GYM y conservan el resto de sus datos.
            val rows = mutableMapOf<Long, Pair<String, String>>()
            db.query("SELECT id, name, category FROM workout_exercises ORDER BY id").use { cursor ->
                while (cursor.moveToNext()) rows[cursor.getLong(0)] = cursor.getString(1) to cursor.getString(2)
            }
            assertEquals(2, rows.size)
            assertEquals("GYM", rows[1]?.second)
            assertEquals("GYM", rows[2]?.second)
            assertEquals("Press banca", rows[1]?.first)
            assertEquals("Plancha", rows[2]?.first)

            db.query("SELECT preferredUnit, secondaryMuscles FROM workout_exercises WHERE id = 2").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("LB", cursor.getString(0))
                assertEquals("FRONT_DELTS,GLUTES", cursor.getString(1))
            }

            // Las hijas y sus claves foráneas siguen intactas.
            db.query("SELECT COUNT(*) FROM session_exercises").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
            assertTrue(db.query("PRAGMA foreign_key_check").use { !it.moveToFirst() })
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private fun createV10Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE workout_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, primaryMuscle TEXT NOT NULL, " +
                "notes TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                "preferredUnit TEXT NOT NULL DEFAULT 'KG', secondaryMuscles TEXT NOT NULL DEFAULT '')"
        )
        db.execSQL("CREATE INDEX index_workout_exercises_name ON workout_exercises(name)")
        db.execSQL(
            "CREATE TABLE workout_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, startedAt INTEGER NOT NULL, endedAt INTEGER, " +
                "status TEXT NOT NULL, unit TEXT NOT NULL, notes TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE session_exercises (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, " +
                "orderIndex INTEGER NOT NULL, notes TEXT NOT NULL, supersetGroupId TEXT, restSeconds INTEGER NOT NULL DEFAULT 90, " +
                "unit TEXT NOT NULL DEFAULT 'KG', " +
                "FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(exerciseId) REFERENCES workout_exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT)"
        )
        db.execSQL("CREATE INDEX index_session_exercises_sessionId ON session_exercises(sessionId)")
        db.execSQL("CREATE INDEX index_session_exercises_exerciseId ON session_exercises(exerciseId)")
    }

    private companion object {
        const val DB_NAME = "migration_10_11_test.db"
    }
}
