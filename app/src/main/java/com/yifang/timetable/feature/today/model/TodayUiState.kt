package com.yifang.timetable.feature.today.model

import com.yifang.timetable.data.model.HomeworkNote
import com.yifang.timetable.data.model.ScheduleTimeFormatter
import com.yifang.timetable.data.model.SemesterStatus
import com.yifang.timetable.data.model.WeekType

enum class TodayScreenPhase {
    LOADING,
    NO_SEMESTER,
    NO_PROFILE,
    NOT_STARTED,
    FINISHED,
    ACTIVE,
}

enum class TodayCourseStatus(val label: String) {
    ONGOING("正在上课"),
    NEXT("下一节"),
    UPCOMING("待上课"),
    FINISHED("已结束"),
}

data class CourseDetail(
    val slotId: Long,
    val courseId: Long,
    val courseName: String,
    val teacher: String?,
    val location: String?,
    val colorHex: String,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val weekType: WeekType,
    val startWeek: Int,
    val endWeek: Int,
    val customWeeks: List<Int>,
    val weekText: String,
    val isCustom: Boolean = false,
) {
    val dayLabel: String get() = weekdayLabel(dayOfWeek)

    val periodText: String
        get() = if (startPeriod == endPeriod) "第${startPeriod}节" else "第${startPeriod}-${endPeriod}节"

    val startTimeText: String get() = ScheduleTimeFormatter.format(startMinuteOfDay)

    val endTimeText: String get() = ScheduleTimeFormatter.format(endMinuteOfDay)

    val timeRangeText: String get() = "$startTimeText – $endTimeText"

    val locationText: String get() = location?.trim()?.takeIf { it.isNotEmpty() } ?: "教室未填写"

    val teacherText: String get() = teacher?.trim()?.takeIf { it.isNotEmpty() } ?: "教师未填写"

    val weekPatternText: String
        get() = when (weekType) {
            WeekType.ALL -> "第${startWeek}-${endWeek}周 · 全部"
            WeekType.ODD -> "第${startWeek}-${endWeek}周 · 单周"
            WeekType.EVEN -> "第${startWeek}-${endWeek}周 · 双周"
            WeekType.CUSTOM -> if (customWeeks.isEmpty()) {
                "自定义周次未填写"
            } else {
                "第${customWeeks.joinToString(",")}周 · 自定义"
            }
        }
}

data class TodayCourseItem(
    val detail: CourseDetail,
    val status: TodayCourseStatus,
)

data class WeekDayHeader(
    val dayOfWeek: Int,
    val dayLabel: String,
    val dateText: String,
    val isToday: Boolean,
)

data class WeekPeriodAxis(
    val periodNumber: Int,
    val startTimeText: String,
    val endTimeText: String,
)

data class WeekCourseBlock(
    val detail: CourseDetail,
    val isOngoing: Boolean = false,
    val isNext: Boolean = false,
)

data class WeekViewState(
    val weekNumber: Int = 1,
    val parityLabel: String = "",
    val weekTitle: String = "第 1 周",
    val dateRangeText: String = "",
    val totalWeeks: Int = 1,
    val currentWeek: Int? = null,
    val isCurrentWeek: Boolean = false,
    val canGoPrevious: Boolean = false,
    val canGoNext: Boolean = false,
    val dayHeaders: List<WeekDayHeader> = emptyList(),
    val periods: List<WeekPeriodAxis> = emptyList(),
    val blocks: List<WeekCourseBlock> = emptyList(),
    val todayColumnDayOfWeek: Int? = null,
)

data class TodayUiState(
    val isLoading: Boolean = true,
    val phase: TodayScreenPhase = TodayScreenPhase.LOADING,
    val todayTitleText: String = "",
    val nowTimeText: String = "",
    val semesterStatus: SemesterStatus? = null,
    val phaseTitle: String? = null,
    val phaseDetail: String? = null,
    val profileName: String? = null,
    val matchedByDate: Boolean = false,
    val currentWeek: Int? = null,
    val currentWeekText: String = "",
    val todayCourses: List<TodayCourseItem> = emptyList(),
    val ongoingCourse: TodayCourseItem? = null,
    val nextCourse: TodayCourseItem? = null,
    val minutesUntilNext: Int? = null,
    val todayCoursesSummary: String = "",
    val selectedDetail: CourseDetail? = null,
    val todayNotes: List<HomeworkNote> = emptyList(),
    val noteEditor: NoteEditorState? = null,
    val message: String? = null,
)
