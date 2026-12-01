package com.tapelog.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.data.local.TapelogDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecordDaoPersistenceTest {

    @Test
    fun recordAndPhotoArePersistedAndRelated() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database.recordDao()
            val recordId = dao.insert(MeasurementRecordEntity(timestamp = 100L, weightKg = 80.0))
            dao.insertPhoto(RecordPhotoEntity(recordId = recordId, relativePath = "photos/$recordId/progress.jpg"))

            val restored = dao.getWithPhotos(recordId)
            assertNotNull(restored)
            assertEquals(80.0, restored!!.record.weightKg!!, 0.0001)
            assertEquals(1, restored.photos.size)
            assertEquals(recordId, restored.photos.single().recordId)
        } finally {
            database.close()
        }
    }

    @Test
    fun replaceAllReplacesRecordsAndPhotosTogether() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = database.recordDao()
            dao.insert(MeasurementRecordEntity(timestamp = 100L, weightKg = 80.0))
            dao.replaceAll(
                records = listOf(MeasurementRecordEntity(id = 42L, timestamp = 200L, weightKg = 75.0)),
                photos = listOf(RecordPhotoEntity(recordId = 42L, relativePath = "photos/42/new.jpg")),
            )

            assertEquals(1, dao.count())
            assertEquals(42L, dao.latestRecord()!!.id)
            assertEquals(1, dao.getWithPhotos(42L)!!.photos.size)
        } finally {
            database.close()
        }
    }
}
