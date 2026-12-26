package com.yifang.timetable.data.repository

import android.content.Context
import android.net.Uri
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeworkImageStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val rootDir: File by lazy {
        File(context.filesDir, IMAGE_DIR).apply { mkdirs() }
    }

    fun newImageFile(): File {
        val name = "${UUID.randomUUID()}.jpg"
        return File(rootDir, name)
    }

    fun fileOf(fileName: String): File = File(rootDir, fileName)

    suspend fun copyFromUri(uri: Uri): String? {
        val target = newImageFile()
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
            target.name
        }.getOrElse {
            runCatching { if (target.exists()) target.delete() }
            null
        }
    }

    fun delete(fileName: String) {
        runCatching { fileOf(fileName).takeIf { it.exists() }?.delete() }
    }

    fun loadThumbnail(fileName: String, reqSizePx: Int = 320): ImageBitmap? {
        val file = fileOf(fileName)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, reqSizePx)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    private fun calculateSampleSize(width: Int, height: Int, reqSizePx: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        var longSide = maxOf(width, height)
        while (longSide / 2 >= reqSizePx) {
            longSide /= 2
            sample *= 2
        }
        return sample
    }

    companion object {
        private const val IMAGE_DIR = "homework_images"
    }
}
