package com.dalean.everthing.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

internal fun exifMatrixFor(orientation: Int): Matrix? = when (orientation) {
    ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
    ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
    ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { postScale(-1f, 1f) }
    ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { postScale(1f, -1f) }
    ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply {
        postRotate(90f)
        postScale(-1f, 1f)
    }
    ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply {
        postRotate(270f)
        postScale(-1f, 1f)
    }
    else -> null
}

internal fun pruneOrphanFiles(
    dir: File,
    referencedFileNames: Set<String>,
    minAgeMillis: Long = 10L * 60L * 1000L,
    nowMillis: Long = System.currentTimeMillis(),
): List<String> {
    val deleted = mutableListOf<String>()
    val files = dir.listFiles() ?: return deleted
    for (file in files) {
        if (!file.isFile) continue
        if (file.name in referencedFileNames) continue
        if ((nowMillis - file.lastModified()) < minAgeMillis) continue
        if (file.delete()) {
            deleted.add(file.name)
        }
    }
    return deleted
}

class ImageStorage(private val context: Context) {

    val imagesDir: File by lazy {
        File(context.filesDir, "images").apply { if (!exists()) mkdirs() }
    }

    private val existsCache = ConcurrentHashMap<String, Boolean>()

    fun resolveImageFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val file = File(imagesDir, fileName)
        val exists = existsCache.getOrPut(fileName) { file.exists() }
        return if (exists) file else null
    }

    fun invalidateCache() {
        existsCache.clear()
    }

    /**
     * Imports a user-picked image (including transparent PNG cutouts from system gallery),
     * applies EXIF orientation, downscales to max 1024px preserving alpha channel,
     * and saves as WebP into filesDir/images/.
     */
    suspend fun importFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ExifInterface(input).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1024) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@withContext null

            val matrix = exifMatrixFor(orientation)
            val oriented = if (matrix != null) {
                val transformed = Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    matrix,
                    true,
                )
                if (transformed !== decoded) decoded.recycle()
                transformed
            } else {
                decoded
            }

            val fileName = "${UUID.randomUUID()}.webp"
            val target = File(imagesDir, fileName)
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            try {
                FileOutputStream(target).use { out ->
                    oriented.compress(format, 88, out)
                }
            } finally {
                oriented.recycle()
            }
            existsCache[fileName] = true
            fileName
        }.getOrNull()
    }

    fun deleteImage(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        val file = File(imagesDir, fileName)
        if (file.exists()) {
            file.delete()
        }
        existsCache[fileName] = false
    }

    fun pruneOrphanImages(
        referencedFileNames: Set<String>,
        minAgeMillis: Long = 10L * 60L * 1000L,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val deleted = pruneOrphanFiles(imagesDir, referencedFileNames, minAgeMillis, nowMillis)
        deleted.forEach { existsCache.remove(it) }
    }

    fun clearAllImages() {
        imagesDir.listFiles()?.forEach { it.delete() }
        existsCache.clear()
    }
}
