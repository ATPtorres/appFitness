package com.tapelog.app.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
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
    }
}
