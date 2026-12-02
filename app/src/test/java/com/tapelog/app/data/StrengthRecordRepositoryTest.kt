package com.tapelog.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tapelog.app.data.local.StrengthRecordEntity
import com.tapelog.app.data.local.TapelogDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StrengthRecordRepositoryTest {

    private lateinit var database: TapelogDatabase
    private lateinit var repository: StrengthRecordRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, TapelogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StrengthRecordRepository(database.strengthRecordDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savesUpdatesAndExposesHistoryNewestFirst() = runBlocking {
        val firstId = repository.save(
            StrengthRecordEntity(timestamp = 100L, squat1rmKg = 100.0, bench1rmKg = 80.0, deadlift1rmKg = 130.0)
        )
        repository.save(StrengthRecordEntity(timestamp = 200L, bench1rmKg = 85.0))

        val all = repository.all()
        assertEquals(2, all.size)
        assertEquals(100L, all.first().timestamp)

        val stored = repository.get(firstId)
        assertNotNull(stored)
        assertEquals(100.0, stored!!.squat1rmKg!!, 0.0001)

        repository.save(stored.copy(bench1rmKg = 82.5))
        assertEquals(82.5, repository.get(firstId)!!.bench1rmKg!!, 0.0001)
        assertEquals(2, repository.records.first().size)
    }

    @Test
    fun deletesSingleRecordAndClearsAll() = runBlocking {
        val id = repository.save(StrengthRecordEntity(timestamp = 100L, bench1rmKg = 80.0))
        repository.save(StrengthRecordEntity(timestamp = 200L, squat1rmKg = 100.0))

        repository.delete(repository.get(id)!!)
        assertNull(repository.get(id))
        assertEquals(1, repository.all().size)

        repository.wipeAll()
        assertTrue(repository.all().isEmpty())
    }

    @Test
    fun rejectsRecordsWithoutLiftsOrWithInvalidValues() = runBlocking {
        val failures = listOf(
            runCatching { repository.save(StrengthRecordEntity(timestamp = 100L)) },
            runCatching { repository.save(StrengthRecordEntity(timestamp = 0L, bench1rmKg = 80.0)) },
            runCatching { repository.save(StrengthRecordEntity(timestamp = 100L, bench1rmKg = 0.0)) },
            runCatching { repository.save(StrengthRecordEntity(timestamp = 100L, bench1rmKg = 1200.0)) },
        )
        assertTrue(failures.all { it.isFailure })
        assertTrue(repository.all().isEmpty())
    }
}
