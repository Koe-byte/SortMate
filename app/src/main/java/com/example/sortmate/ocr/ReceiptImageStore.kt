package com.example.sortmate.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Copies the CameraX cache image into app storage so the receipt survives cache eviction. */
object ReceiptImageStore {

    private const val MAX_BYTES = 10L * 1024 * 1024

    /** Rotate camera images before re-encoding, without sharing their EXIF metadata. */
    suspend fun copyToInternalStorage(context: Context, source: Uri): String? = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, "receipts").apply { mkdirs() }
        val destination = File(directory, "receipt-${UUID.randomUUID()}.jpg")
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 4096) inSampleSize *= 2
            }
            val orientation = resolver.openInputStream(source)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val bitmap = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext null
            val rotated = if (degrees == 0f) bitmap else Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true,
            )
            try {
                check(destination.outputStream().use { rotated.compress(Bitmap.CompressFormat.JPEG, 85, it) })
                check(destination.length() in 1..MAX_BYTES)
                destination.absolutePath
            } finally {
                if (rotated !== bitmap) rotated.recycle()
                bitmap.recycle()
            }
        } catch (_: Exception) {
            destination.delete()
            null
        }
    }

    /** Old receipt_uri values may have come from another device. Never follow arbitrary paths. */
    fun findLocalFile(filesDir: File, path: String?): File? {
        if (path == null) return null
        return try {
            val file = File(path).canonicalFile
            file.takeIf {
                it.parentFile == File(filesDir, "receipts").canonicalFile &&
                    it.name.startsWith("receipt-") && it.name.endsWith(".jpg") &&
                    it.isFile && it.canRead() && it.length() > 0
            }
        } catch (_: IOException) {
            null
        }
    }

    fun readForUpload(filesDir: File, path: String?): ByteArray? = try {
        findLocalFile(filesDir, path)?.takeIf { it.length() <= MAX_BYTES }?.readBytes()
    } catch (_: IOException) {
        null
    }

    fun decodePreview(decode: (BitmapFactory.Options) -> Bitmap?): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decode(options)
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 4096) {
            options.inSampleSize *= 2
        }
        options.inJustDecodeBounds = false
        return decode(options)
    }
}
