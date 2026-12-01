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

    fun resolve(relativePath: String): File {
        val base = root.canonicalFile
        val target = File(base, relativePath).canonicalFile
        require(target.path.startsWith(base.path + File.separator)) { "Ruta de archivo no válida." }
        return target
    }

    fun captureTempFile(): File = File(pendingDir, "capture_${System.currentTimeMillis()}.jpg")

    /** Importa una imagen de galería (content Uri). Devuelve ruta relativa o null. */
    fun importGallery(uri: Uri, recordId: Long?): String? {
        val bitmap = decodeScaled(uri) ?: return null
        return persist(bitmap, recordId)
    }

    /** Importa la foto tomada con la cámara (archivo temporal de la app). */
    fun importCameraFile(file: File, recordId: Long?): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            file.delete()
            return null
        }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1280) sample *= 2
        val bitmap = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: run { file.delete(); return null }
        file.delete()
        val scaled = if (maxOf(bitmap.width, bitmap.height) > 1280) {
            val factor = 1280.0 / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt(), (bitmap.height * factor).toInt(), true)
                .also { if (it !== bitmap) bitmap.recycle() }
        } else bitmap
        return persist(scaled, recordId)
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

    /** Escribe una imagen restaurada con nombre generado localmente. */
    fun writeRestoredImage(recordId: Long, bytes: ByteArray): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Una fotografía del respaldo no es válida." }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1280) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: error("No se pudo procesar una fotografía del respaldo.")
        val scaled = if (maxOf(bitmap.width, bitmap.height) > 1280) {
            val factor = 1280.0 / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt(), (bitmap.height * factor).toInt(), true)
                .also { if (it !== bitmap) bitmap.recycle() }
        } else bitmap
        val dir = File(photosRoot, recordId.toString()).apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        try {
            FileOutputStream(file).use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, 80, out) }
        } finally {
            scaled.recycle()
        }
        return "photos/$recordId/${file.name}"
    }

    fun deleteAllExcept(keepRelativePaths: List<String>) {
        val keep = keepRelativePaths.map { resolve(it).canonicalPath }.toSet()
        photosRoot.walkTopDown().filter { it.isFile && it.canonicalPath !in keep }.forEach { it.delete() }
        photosRoot.walkBottomUp()
            .filter { it.isDirectory && it != photosRoot && it.listFiles().isNullOrEmpty() }
            .forEach { it.delete() }
        pendingDir.listFiles()?.forEach { it.delete() }
    }

    fun reportsDir(): File = reportsDir

    private fun persist(bitmap: Bitmap, recordId: Long?): String {
        val dir = if (recordId != null) File(photosRoot, recordId.toString()).apply { mkdirs() } else pendingDir
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
        } finally {
            bitmap.recycle()
        }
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
                val original = bitmap
                bitmap = Bitmap.createScaledBitmap(original, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
                if (bitmap !== original) original.recycle()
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
