package com.tapelog.app.data

import com.tapelog.app.data.local.MeasurementRecordEntity
import com.tapelog.app.data.local.RecordPhotoEntity
import com.tapelog.app.data.local.RecordWithPhotos
import com.tapelog.app.data.local.RecordDao
import com.tapelog.app.domain.model.PhotoType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Foto nueva pendiente de asociar a un registro, con su clasificación. */
data class PendingPhoto(
    val relativePath: String,
    val photoType: PhotoType = PhotoType.UNKNOWN,
)

class RecordRepository(
    private val dao: RecordDao,
    private val photoManager: PhotoManager,
) {
    val records: Flow<List<RecordWithPhotos>> = dao.observeAllWithPhotos()

    suspend fun getWithPhotos(id: Long): RecordWithPhotos? = dao.getWithPhotos(id)
    suspend fun firstRecord(): MeasurementRecordEntity? = dao.firstRecord()
    suspend fun latestRecord(): MeasurementRecordEntity? = dao.latestRecord()
    suspend fun count(): Int = dao.count()

    /**
     * Crea o actualiza un registro.
     * @param pendingPhotos fotos nuevas (carpeta pending) que mover al registro.
     * @param photoIdsToDelete ids de fotos existentes que se eliminan junto con su archivo.
     * @param photoTypes clasificación final de las fotos existentes que cambiaron de tipo.
     */
    suspend fun save(
        record: MeasurementRecordEntity,
        pendingPhotos: List<PendingPhoto> = emptyList(),
        photoIdsToDelete: List<Long> = emptyList(),
        photoTypes: Map<Long, PhotoType> = emptyMap(),
    ): Long {
        val recordId = if (record.id == 0L) {
            dao.insert(record)
        } else {
            dao.update(record)
            record.id
        }
        for (pending in pendingPhotos) {
            val finalRel = photoManager.movePendingToRecord(pending.relativePath, recordId) ?: continue
            dao.insertPhoto(
                RecordPhotoEntity(
                    recordId = recordId,
                    relativePath = finalRel,
                    photoType = pending.photoType.name,
                )
            )
        }
        if (photoIdsToDelete.isNotEmpty()) {
            val existing = dao.photosFor(recordId)
            for (photo in existing.filter { it.id in photoIdsToDelete }) {
                photoManager.delete(photo.relativePath)
                dao.deletePhoto(photo)
            }
        }
        photoTypes.forEach { (photoId, type) -> dao.updatePhotoType(photoId, type.name) }
        return recordId
    }

    suspend fun updatePhotoType(photoId: Long, photoType: PhotoType) =
        dao.updatePhotoType(photoId, photoType.name)

    suspend fun delete(recordWithPhotos: RecordWithPhotos) {
        recordWithPhotos.photos.forEach { photoManager.delete(it.relativePath) }
        dao.delete(recordWithPhotos.record)
    }

    suspend fun allAsc(): List<MeasurementRecordEntity> = dao.allRecordsAsc()

    /** Borra todos los registros y fotos (usado en ajustes con confirmación). */
    suspend fun wipeAll() {
        dao.clearPhotos()
        dao.clearAll()
        photoManager.deleteAll()
    }

    suspend fun getPhoto(photoId: Long): RecordPhotoEntity? =
        dao.allRecordsAsc().flatMap { dao.photosFor(it.id) }.firstOrNull { it.id == photoId }

    /** Registros ordenados cronológicamente para comparaciones. */
    suspend fun recordsList(): List<RecordWithPhotos> = records.first()
}
