package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Stores user-picked recipe photos (from Android's zero-permission Photo Picker)
 * inside app-private internal storage so they survive URI permission expiration
 * and remain 100% available offline without requesting broad storage permissions.
 */
object RecipePhotoStorage {

    private const val DIR_NAME = "custom_recipes"
    private const val MAX_DIMENSION_PX = 1080
    private const val JPEG_QUALITY = 85

    suspend fun importPickedPhoto(
        context: Context,
        sourceUri: Uri,
        recipeId: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val safeId = recipeId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val destFile = File(dir, "${safeId}_${System.currentTimeMillis()}.jpg")

            val resolver = context.contentResolver
            val decoded = resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }

            if (decoded != null) {
                val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                if (scaled !== decoded) {
                    decoded.recycle()
                }
                scaled.recycle()
            } else {
                resolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
            }

            Uri.fromFile(destFile).toString()
        }.getOrNull()
    }

    fun deletePhotoIfLocal(thumbnailUrl: String) {
        if (!thumbnailUrl.startsWith("file://")) return
        runCatching {
            val path = Uri.parse(thumbnailUrl).path ?: return
            val file = File(path)
            if (file.exists() && file.parentFile?.name == DIR_NAME) {
                file.delete()
            }
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = maxOf(width, height)
        if (largest <= maxDim || width <= 0 || height <= 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
