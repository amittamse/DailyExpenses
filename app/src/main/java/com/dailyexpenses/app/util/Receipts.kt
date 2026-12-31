package com.dailyexpenses.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

/**
 * Stores receipt/screenshot images in the app's private files dir,
 * downscaled to keep the app small.
 */
object Receipts {

    private const val MAX_DIMENSION = 1600
    private const val JPEG_QUALITY = 85

    private fun dir(context: Context): File =
        File(context.filesDir, "receipts").apply { mkdirs() }

    /**
     * Copies an image from [uri] into app storage, downsampled to at most
     * [MAX_DIMENSION] px on the long edge. Returns the absolute file path,
     * or null if the image could not be read.
     */
    fun saveFromUri(context: Context, uri: android.net.Uri): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > MAX_DIMENSION) sample *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val file = File(dir(context), "img_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            File(path).delete()
        } catch (_: Exception) {
        }
    }
}