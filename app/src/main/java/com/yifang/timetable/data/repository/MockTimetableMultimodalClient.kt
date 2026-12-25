package com.yifang.timetable.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.yifang.timetable.data.model.ImportPreview
import com.yifang.timetable.data.model.ImportedCourse
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.model.buildImportWarnings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Mock 多模态客户端：
 * - 图片走预置 Mock 数据；
 * - CSV 读取真实文件内容，支持 UTF-8 / GBK；
 * - Excel 暂返回预置 Mock 数据，真实解析替换 TimetableMultimodalClient 绑定即可。
 */
@Singleton
class MockTimetableMultimodalClient @Inject constructor(
    @ApplicationContext private val context: Context,
) : TimetableMultimodalClient {
    override suspend fun parseImage(uri: Uri): ImportPreview {
        delay(900)
        val sourceName = resolveDisplayName(uri, "课表图片")
        val header = readHeader(uri)
        val kind = ImportFileTypeDetector.detect(sourceName, header)
        if (kind != ImportFileKind.IMAGE) {
            throw IllegalArgumentException("无法识别图片类型，请选择 PNG、JPG、WebP 等图片文件")
        }
        val courses = mockImageCourses()
        return ImportPreview(
            sourceName = sourceName,
            courses = courses,
            warnings = buildImportWarnings(courses),
        )
    }

    override suspend fun parseFile(uri: Uri, mimeType: String?): ImportPreview {
        val sourceName = resolveDisplayName(uri, "课表文件")
        val header = readHeader(uri)
        return when (ImportFileTypeDetector.detect(sourceName, header)) {
            ImportFileKind.IMAGE -> parseImage(uri)

            ImportFileKind.CSV -> {
                delay(650)
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalArgumentException("无法读取所选文件")
                }
                val text = CsvTimetableParser.decodeBytes(bytes)
                CsvTimetableParser.parse(text, sourceName)
            }

            ImportFileKind.EXCEL_XLSX,
            ImportFileKind.EXCEL_XLS,
            -> {
                delay(750)
                val courses = mockFileCourses()
                ImportPreview(
                    sourceName = sourceName,
                    courses = courses,
                    warnings = buildImportWarnings(courses),
                )
            }

            ImportFileKind.UNKNOWN -> throw IllegalArgumentException(
                "无法识别文件类型（mimeType=${mimeType ?: "未知"}），仅支持图片、CSV、XLS、XLSX",
            )
        }
    }

    private fun mockImageCourses(): List<ImportedCourse> = listOf(
        ImportedCourse(
            id = "image-1",
            name = "高等数学",
            teacher = "张老师",
            location = "教学楼 A-203",
            dayOfWeek = 1,
            startPeriod = 1,
            endPeriod = 2,
            startWeek = 1,
            endWeek = 16,
            weekType = WeekType.ALL,
            confidence = 0.96f,
            colorHex = "#4F6BED",
        ),
        ImportedCourse(
            id = "image-2",
            name = "大学英语",
            teacher = "李老师",
            location = "教学楼 B-105",
            dayOfWeek = 2,
            startPeriod = 3,
            endPeriod = 4,
            startWeek = 1,
            endWeek = 16,
            weekType = WeekType.ALL,
            confidence = 0.58f,
            colorHex = "#E07A5F",
        ),
        ImportedCourse(
            id = "image-3",
            name = "数据结构",
            teacher = "王老师",
            location = null,
            dayOfWeek = 3,
            startPeriod = 5,
            endPeriod = 6,
            startWeek = 1,
            endWeek = 16,
            weekType = WeekType.ALL,
            confidence = 0.92f,
            colorHex = "#3D9970",
        ),
        ImportedCourse(
            id = "image-4",
            name = "形势与政策",
            teacher = "赵老师",
            location = "公教楼 201",
            dayOfWeek = 4,
            startPeriod = 7,
            endPeriod = 8,
            startWeek = 0,
            endWeek = 0,
            weekType = WeekType.ALL,
            confidence = 0.86f,
            colorHex = "#9B5DE5",
        ),
    )

    private fun mockFileCourses(): List<ImportedCourse> = listOf(
        ImportedCourse(
            id = "file-1",
            name = "线性代数",
            teacher = "周老师",
            location = "教学楼 A-101",
            dayOfWeek = 1,
            startPeriod = 3,
            endPeriod = 4,
            startWeek = 1,
            endWeek = 16,
            weekType = WeekType.ALL,
            confidence = 1f,
            colorHex = "#2A9D8F",
        ),
        ImportedCourse(
            id = "file-2",
            name = "计算机网络",
            teacher = "陈老师",
            location = "",
            dayOfWeek = 2,
            startPeriod = 5,
            endPeriod = 6,
            startWeek = 1,
            endWeek = 16,
            weekType = WeekType.ALL,
            confidence = 0.95f,
            colorHex = "#F4A261",
        ),
        ImportedCourse(
            id = "file-3",
            name = "体育",
            teacher = "刘老师",
            location = "田径场",
            dayOfWeek = 5,
            startPeriod = 3,
            endPeriod = 4,
            startWeek = 0,
            endWeek = 0,
            weekType = WeekType.ALL,
            confidence = 0.91f,
            colorHex = "#457B9D",
        ),
    )

    private fun readHeader(uri: Uri, size: Int = 16): ByteArray =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(size)
                val count = input.read(buffer)
                if (count > 0) buffer.copyOf(count) else ByteArray(0)
            }
        }.getOrNull() ?: ByteArray(0)

    private fun resolveDisplayName(uri: Uri, fallback: String): String {
        if (uri.scheme == "content") {
            val queried = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) cursor.getString(index) else null
                    } else {
                        null
                    }
                }
            }.getOrNull()
            if (!queried.isNullOrBlank()) return queried
        }

        var candidate = uri.toString().substringAfterLast('/').substringBefore('?')
        candidate = candidate
            .replace("%3A", ":", ignoreCase = true)
            .replace("%2F", "/", ignoreCase = true)
            .removePrefix("document:")
            .substringAfterLast('/')
            .substringAfterLast(':')
        val looksLikeOpaqueId = candidate.isBlank() || candidate.all { it.isDigit() }
        if (looksLikeOpaqueId) return fallback
        return candidate.replaceFirstChar { it.titlecase(Locale.ROOT) }
    }
}