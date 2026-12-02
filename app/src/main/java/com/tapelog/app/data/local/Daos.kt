package com.tapelog.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {

    @Transaction
    @Query("SELECT * FROM records ORDER BY timestamp DESC")
    fun observeAllWithPhotos(): Flow<List<RecordWithPhotos>>

    @Transaction
    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun getWithPhotos(id: Long): RecordWithPhotos?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MeasurementRecordEntity): Long

    @Update
    suspend fun update(record: MeasurementRecordEntity)

    @Delete
    suspend fun delete(record: MeasurementRecordEntity)

    @Query("SELECT * FROM records ORDER BY timestamp ASC LIMIT 1")
    suspend fun firstRecord(): MeasurementRecordEntity?

    @Query("SELECT * FROM records ORDER BY timestamp DESC LIMIT 1")
    suspend fun latestRecord(): MeasurementRecordEntity?

    @Query("SELECT COUNT(*) FROM records")
    suspend fun count(): Int

    @Query("SELECT * FROM records ORDER BY timestamp ASC")
    suspend fun allRecordsAsc(): List<MeasurementRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: RecordPhotoEntity): Long

    @Query("SELECT * FROM photos WHERE recordId = :recordId")
    suspend fun photosFor(recordId: Long): List<RecordPhotoEntity>

    @Delete
    suspend fun deletePhoto(photo: RecordPhotoEntity)

    @Query("UPDATE photos SET photoType = :photoType WHERE id = :photoId")
    suspend fun updatePhotoType(photoId: Long, photoType: String)

    @Query("DELETE FROM photos WHERE recordId = :recordId")
    suspend fun deletePhotosFor(recordId: Long)

    @Query("DELETE FROM records")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<MeasurementRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<RecordPhotoEntity>)

    @Transaction
    suspend fun replaceAll(records: List<MeasurementRecordEntity>, photos: List<RecordPhotoEntity>) {
        clearPhotos()
        clearAll()
        insertRecords(records)
        if (photos.isNotEmpty()) insertPhotos(photos)
    }

    @Query("DELETE FROM photos")
    suspend fun clearPhotos()
}

@Dao
interface StrengthRecordDao {
    @Query("SELECT * FROM strength_records ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<StrengthRecordEntity>>

    @Query("SELECT * FROM strength_records WHERE id = :id")
    suspend fun get(id: Long): StrengthRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: StrengthRecordEntity): Long

    @Update
    suspend fun update(record: StrengthRecordEntity)

    @Delete
    suspend fun delete(record: StrengthRecordEntity)

    @Query("DELETE FROM strength_records")
    suspend fun clearAll()

    @Query("SELECT * FROM strength_records ORDER BY timestamp ASC")
    suspend fun allRecords(): List<StrengthRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<StrengthRecordEntity>)
}
