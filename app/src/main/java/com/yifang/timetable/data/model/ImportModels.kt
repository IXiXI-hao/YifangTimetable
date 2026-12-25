package com.yifang.timetable.data.model

const val LOW_CONFIDENCE_THRESHOLD = 0.7f

data class ImportPreview(
    val sourceName: String,
    val courses: List<ImportedCourse>,
    val warnings: List<ImportWarning>,
)

data class ImportedCourse(
    val id: String,
    val name: String,
    val teacher: String?,
    val location: String?,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val startWeek: Int,
    val endWeek: Int,
    val weekType: WeekType,
    val confidence: Float,
    val colorHex: String,
    val confirmedByUser: Boolean = false,
    val customWeeks: List<Int> = emptyList(),
    val duplicate: DuplicateInfo? = null,
    val resolution: DuplicateResolution = DuplicateResolution.SKIP,
)

data class DuplicateInfo(
    val existingCourseId: Long,
    val existingTeacher: String?,
    val existingLocation: String?,
    val existingColorHex: String?,
)

enum class DuplicateResolution {
    SKIP,
    OVERWRITE,
    KEEP_BOTH,
}

enum class ImportWarningType {
    LOW_CONFIDENCE,
    MISSING_LOCATION,
    UNCLEAR_WEEK_RANGE,
}

data class ImportWarning(
    val id: String,
    val courseId: String,
    val type: ImportWarningType,
    val message: String,
)

fun buildImportWarnings(courses: List<ImportedCourse>): List<ImportWarning> =
    courses.flatMap { course ->
        buildList {
            if (!course.confirmedByUser && course.confidence < LOW_CONFIDENCE_THRESHOLD) {
                val percent = (course.confidence * 100).toInt()
                add(
                    ImportWarning(
                        id = "${course.id}-low-confidence",
                        courseId = course.id,
                        type = ImportWarningType.LOW_CONFIDENCE,
                        message = "识别置信度较低（$percent%），请核对课程信息",
                    ),
                )
            }
            if (course.location.isNullOrBlank()) {
                add(
                    ImportWarning(
                        id = "${course.id}-missing-location",
                        courseId = course.id,
                        type = ImportWarningType.MISSING_LOCATION,
                        message = "教室为空，请补充上课地点",
                    ),
                )
            }
            if (
                course.startWeek <= 0 ||
                course.endWeek <= 0 ||
                course.endWeek < course.startWeek
            ) {
                add(
                    ImportWarning(
                        id = "${course.id}-unclear-week-range",
                        courseId = course.id,
                        type = ImportWarningType.UNCLEAR_WEEK_RANGE,
                        message = "周次不明确，请补充起止周",
                    ),
                )
            }
        }
    }