package com.yifang.timetable.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import com.yifang.timetable.data.local.AppDatabase
import com.yifang.timetable.data.local.CourseDao
import com.yifang.timetable.data.local.CourseEntity
import com.yifang.timetable.data.local.TimeSlotDao
import com.yifang.timetable.data.local.TimeSlotEntity
import com.yifang.timetable.data.model.DuplicateInfo
import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.data.model.ImportPreview
import com.yifang.timetable.data.model.ImportedCourse
import com.yifang.timetable.data.model.NormalizedWeekPattern
import com.yifang.timetable.data.model.toDuplicateKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineTimetableImportRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val multimodalClient: TimetableMultimodalClient,
    private val database: AppDatabase,
    private val courseDao: CourseDao,
    private val timeSlotDao: TimeSlotDao,
) : TimetableImportRepository {
    override suspend fun parseImage(uri: Uri): ImportPreview =
        multimodalClient.parseImage(uri)

    override suspend fun parseFile(uri: Uri, mimeType: String?): ImportPreview {
        val resolvedMimeType = mimeType ?: runCatching {
            context.contentResolver.getType(uri)
        }.getOrNull()
        return multimodalClient.parseFile(uri, resolvedMimeType)
    }

    override suspend fun markDuplicates(
        profileId: Long?,
        courses: List<ImportedCourse>,
    ): List<ImportedCourse> {
        if (profileId == null) {
            return courses.map { it.copy(duplicate = null, resolution = DuplicateResolution.SKIP) }
        }
        return courses.map { course ->
            val existing = findDuplicate(profileId, course)
            val duplicate = existing?.let {
                DuplicateInfo(
                    existingCourseId = it.id,
                    existingTeacher = it.teacher,
                    existingLocation = it.location,
                    existingColorHex = it.colorHex,
                )
            }
            val keepPreviousChoice = duplicate != null &&
                course.duplicate?.existingCourseId == duplicate.existingCourseId
            course.copy(
                duplicate = duplicate,
                resolution = if (duplicate != null) {
                    if (keepPreviousChoice) course.resolution else DuplicateResolution.SKIP
                } else {
                    DuplicateResolution.SKIP
                },
            )
        }
    }

    override suspend fun write(profileId: Long, courses: List<ImportedCourse>): Int =
        database.withTransaction {
            var written = 0
            courses.forEachIndexed { index, imported ->
                if (imported.duplicate != null && imported.resolution == DuplicateResolution.SKIP) {
                    return@forEachIndexed
                }

                val existing = findDuplicate(profileId, imported)
                if (imported.duplicate == null && existing != null) {
                    // 预览后数据库发生变化，原课程已变成重复项，按安全默认跳过。
                    return@forEachIndexed
                }

                val colorHex = imported.colorHex.ifBlank {
                    fallbackColors[index % fallbackColors.size]
                }
                if (
                    imported.duplicate != null &&
                    imported.resolution == DuplicateResolution.OVERWRITE &&
                    existing != null
                ) {
                    courseDao.update(
                        existing.copy(
                            name = imported.name.trim(),
                            teacher = imported.teacher?.trim()?.takeIf { it.isNotBlank() },
                            location = imported.location?.trim()?.takeIf { it.isNotBlank() },
                            colorHex = colorHex,
                        ),
                    )
                    written++
                } else {
                    val courseId = courseDao.upsert(
                        CourseEntity(
                            profileId = profileId,
                            name = imported.name.trim(),
                            teacher = imported.teacher?.trim()?.takeIf { it.isNotBlank() },
                            location = imported.location?.trim()?.takeIf { it.isNotBlank() },
                            colorHex = colorHex,
                        ),
                    )
                    val pattern = NormalizedWeekPattern.from(
                        weekType = imported.weekType,
                        startWeek = imported.startWeek,
                        endWeek = imported.endWeek,
                        customWeeks = imported.customWeeks,
                    )
                    timeSlotDao.upsert(
                        TimeSlotEntity(
                            courseId = courseId,
                            dayOfWeek = imported.dayOfWeek,
                            startPeriod = imported.startPeriod,
                            endPeriod = imported.endPeriod,
                            startWeek = pattern.startWeek,
                            endWeek = pattern.endWeek,
                            weekType = pattern.weekType.name,
                            customWeeks = pattern.customWeeksText,
                        ),
                    )
                    written++
                }
            }
            written
        }

    private suspend fun findDuplicate(
        profileId: Long,
        course: ImportedCourse,
    ): CourseEntity? {
        val key = course.toDuplicateKey(profileId)
        return courseDao.findDuplicate(
            profileId = key.profileId,
            normalizedName = key.name,
            dayOfWeek = key.dayOfWeek,
            startPeriod = key.startPeriod,
            endPeriod = key.endPeriod,
            weekType = key.weekType,
            startWeek = key.startWeek,
            endWeek = key.endWeek,
            customWeeks = key.customWeeks,
            isCustom = key.isCustom,
        )
    }

    private companion object {
        val fallbackColors = listOf(
            "#4F6BED",
            "#E07A5F",
            "#3D9970",
            "#9B5DE5",
            "#F4A261",
            "#2A9D8F",
        )
    }
}