package com.yifang.timetable.data.model

import kotlinx.serialization.json.Json

data class HomeworkNote(
    val id: Long = 0,
    val courseId: Long?,
    val courseName: String,
    val noteDateEpochDay: Long,
    val content: String?,
    val imagePaths: String?,
    val remindAtEpochMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun imageList(): List<String> = parseImagePaths(imagePaths)

    companion object {
        private val imageJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encodeImagePaths(images: List<String>): String? {
            if (images.isEmpty()) return null
            return imageJson.encodeToString(images)
        }

        fun parseImagePaths(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                imageJson.decodeFromString<List<String>>(raw)
            }.getOrDefault(emptyList())
        }
    }
}
