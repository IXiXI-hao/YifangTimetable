package com.yifang.timetable.data.repository

import android.net.Uri
import com.yifang.timetable.data.model.ImportPreview
import com.yifang.timetable.data.model.ImportedCourse

interface TimetableImportRepository {
    suspend fun parseImage(uri: Uri): ImportPreview

    suspend fun parseFile(uri: Uri, mimeType: String? = null): ImportPreview

    suspend fun markDuplicates(
        profileId: Long?,
        courses: List<ImportedCourse>,
    ): List<ImportedCourse>

    suspend fun write(profileId: Long, courses: List<ImportedCourse>): Int
}