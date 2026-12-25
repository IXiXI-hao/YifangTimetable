package com.yifang.timetable.feature.imports.model

import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.data.model.ImportPreview
import com.yifang.timetable.data.model.ImportWarning
import com.yifang.timetable.data.model.ImportedCourse
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.model.buildImportWarnings

enum class ImportStage {
    SOURCE,
    PARSING,
    PREVIEW,
    SUCCESS,
}

data class ImportUiState(
    val stage: ImportStage = ImportStage.SOURCE,
    val sourceLabel: String? = null,
    val preview: ImportPreview? = null,
    val editor: CourseDraft? = null,
    val editorError: String? = null,
    val isSaving: Boolean = false,
    val savedCount: Int = 0,
    val errorMessage: String? = null,
) {
    val allCourses: List<ImportedCourse>
        get() = preview?.courses.orEmpty()

    val duplicateCourses: List<ImportedCourse>
        get() = allCourses.filter { it.duplicate != null }

    val skippedDuplicateCount: Int
        get() = duplicateCourses.count { it.resolution == DuplicateResolution.SKIP }

    /**
     * 真正会参与写入的课程：非重复项 + 重复项中选择「覆盖」或「保留两者」的项。
     */
    val activeCourses: List<ImportedCourse>
        get() = allCourses.filter { course ->
            course.duplicate == null || course.resolution != DuplicateResolution.SKIP
        }

    val warnings: List<ImportWarning>
        get() = buildImportWarnings(activeCourses)

    val canConfirm: Boolean
        get() = stage == ImportStage.PREVIEW &&
            activeCourses.isNotEmpty() &&
            warnings.isEmpty() &&
            !isSaving
}

data class CourseDraft(
    val id: String? = null,
    val name: String = "",
    val teacher: String = "",
    val location: String = "",
    val dayOfWeek: Int = 1,
    val startPeriod: String = "1",
    val endPeriod: String = "2",
    val startWeek: String = "1",
    val endWeek: String = "16",
    val weekType: WeekType = WeekType.ALL,
    val customWeeks: String = "",
    val confidence: Float = 1f,
    val colorHex: String = "#4F6BED",
)

fun ImportedCourse.toDraft() = CourseDraft(
    id = id,
    name = name,
    teacher = teacher.orEmpty(),
    location = location.orEmpty(),
    dayOfWeek = dayOfWeek,
    startPeriod = startPeriod.toString(),
    endPeriod = endPeriod.toString(),
    startWeek = startWeek.toString(),
    endWeek = endWeek.toString(),
    weekType = weekType,
    customWeeks = customWeeks.joinToString(","),
    confidence = confidence,
    colorHex = colorHex,
)