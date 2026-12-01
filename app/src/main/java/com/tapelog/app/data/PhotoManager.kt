package com.tapelog.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.io.copyTo
import kotlin.io.readBytes
import kotlin.io.use

/**
 * Guarda las fotos en el almacenamiento privado de la app (filesDir/photos),
 * redimensionadas a máximo 1280 px y comprimidas en JPEG calidad 80 para
 * conservar nitidez sin ocupar espacio innecesario.
 */
class PhotoManager(private val context: Context) {

    private val root get() = context.filesDir
    private val photosRoot get() = File(root, "photos").apply { mkdirs() }
    private val pendingDir get() = File(root, "pending").apply { mkdirs() }
    private val reportsDir get() = File(root, "reports").apply { mkdirs() }

    fun resolve(relativePath: String): File = File(root, relativePath)

    fun captureTempFile(): File = File(pendingDir, "capture_${System.currentTimeMillis()}.jpg")

    /** Importa una imagen de galería (content Uri). Devuelve ruta relativa o null. */
    fun importGallery(uri: Uri, recordId: Long?): String? {
        val bitmap = decodeScaled(uri) ?: return null
        return persist(bitmap, recordId)
    }

    /** Importa la foto tomada con la cámara (archivo temporal de la app). */
    fun importCameraFile(file: File, recordId: Long?): String? {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        file.delete()
        return persist(bitmap, recordId)
    }

    /** Mueve una foto pendiente (nuevo registro) a la carpeta definitiva del registro. */
    fun movePendingToRecord(relativePath: String, recordId: Long): String? {
        val src = resolve(relativePath)
        if (!src.exists()) return null
        val destDir = File(photosRoot, recordId.toString()).apply { mkdirs() }
        val dest = File(destDir, src.name)
        val moved = src.copyTo(dest, overwrite = true)
        src.delete()
        return "photos/$recordId/${moved.name}"
    }

    fun delete(relativePath: String) {
        runCatching { resolve(relativePath).delete() }
    }

    fun deleteAll() {
        photosRoot.listFiles()?.forEach { it.deleteRecursively() }
        pendingDir.listFiles()?.forEach { it.delete() }
    }

    /** (número de fotos, bytes totales) de la carpeta de fotos. */
    fun photosStats(): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        photosRoot.walkTopDown().forEach { if (it.isFile) { count++; bytes += it.length() } }
        return count to bytes
    }

    /** Escribe bytes restaurados desde un respaldo ZIP. */
    fun writeRestoredImage(recordId: Long, fileName: String, bytes: ByteArray): String {
        val dir = File(photosRoot, recordId.toString()).apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        return "photos/$recordId/$fileName"
    }

    fun reportsDir(): File = reportsDir

    private fun persist(bitmap: Bitmap, recordId: Long?): String {
        val dir = if (recordId != null) File(photosRoot, recordId.toString()).apply { mkdirs() } else pendingDir
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
        }
        bitmap.recycle()
        val prefix = if (recordId != null) "photos/$recordId" else "pending"
        return "$prefix/${file.name}"
    }

    private fun decodeScaled(uri: Uri, maxDim: Int = 1280): Bitmap? {
        val bounds = BitmapFactory.Options()
        context.contentResolver.openInputStream(uri)?.use { input ->
            bounds.inJustDecodeBounds = true
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0) return null
        context.contentResolver.openInputStream(uri)?.use { input ->
            val opts = BitmapFactory.Options()
            var sample = 1
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxSide / sample > maxDim) sample *= 2
            opts.inSampleSize = sample
            opts.inJustDecodeBounds = false
            var bitmap = BitmapFactory.decodeStream(input, null, opts) ?: return null
            val w = bitmap.width
            val h = bitmap.height
            if (maxOf(w, h) > maxDim) {
                val scale = maxDim.toDouble() / maxOf(w, h)
                bitmap = Bitmap.createScaledBitmap(bitmap, (w * scale).toInt(), (h * scale).toInt(), true)
            }
            return bitmap
        }
        return null
    }

    /** Bytes de una imagen (usado para el respaldo ZIP). */
    fun readBytes(relativePath: String): ByteArray? = resolve(relativePath).takeIf { it.exists() }?.readBytes()

    @Suppress("unused")
    private fun fromBytes(bytes: ByteArray): Bitmap? =
        BitmapFactory.decodeStream(ByteArrayInputStream(bytes))
}
