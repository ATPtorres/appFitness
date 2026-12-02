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
 * Valida la migración 5 → 6 sobre una base de datos v5 creada a mano:
 * la columna photoType debe añadirse con valor por defecto UNKNOWN para las
 * fotos antiguas y para las nuevas inserciones.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PhotoTypeMigrationTest {

    @Test
    fun migrationAddsPhotoTypeWithUnknownDefault() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE photos (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "recordId INTEGER NOT NULL, " +
                                "relativePath TEXT NOT NULL, " +
                                "createdAt INTEGER NOT NULL)"
                        )
                        db.execSQL("CREATE INDEX index_photos_recordId ON photos (recordId)")
                        db.execSQL(
                            "INSERT INTO photos (recordId, relativePath, createdAt) VALUES (1, 'photos/1/old.jpg', 10)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            TapelogDatabase.MIGRATION_5_6.migrate(db)

            db.query("SELECT photoType FROM photos").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("UNKNOWN", cursor.getString(0))
            }

            db.execSQL(
                "INSERT INTO photos (recordId, relativePath, createdAt) VALUES (1, 'photos/1/new.jpg', 20)"
            )
            db.query("SELECT photoType FROM photos WHERE relativePath = 'photos/1/new.jpg'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("UNKNOWN", cursor.getString(0))
            }
        } finally {
            helper.close()
            context.deleteDatabase(DB_NAME)
        }
    }

    private companion object {
        const val DB_NAME = "migration_5_6_test.db"
    }
}
