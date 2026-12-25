package com.yifang.timetable.feature.today.model

import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.ScheduleTimeFormatter
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.SemesterCalculator
import com.yifang.timetable.data.model.SemesterPhase
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.model.WeekType
import java.util.Calendar
import java.util.Locale

data class NowSnapshot(
    val epochDay: Long,
    val dayOfWeek: Int,
    val minuteOfDay: Int,
    val millisOfDay: Long,
    val timeText: String,
    val dateText: String,
) {
    companion object {
        fun now(calendar: Calendar = Calendar.getInstance()): NowSnapshot {
            val epochDay = EpochDayUtils.todayEpochDay(
                nowMillis = calendar.timeInMillis,
                timeZone = calendar.timeZone,
            )
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)
            val second = calendar.get(Calendar.SECOND)
            val millisecond = calendar.get(Calendar.MILLISECOND)
            val minuteOfDay = hour * 60 + minute
            return NowSnapshot(
                epochDay = epochDay,
                dayOfWeek = dayOfWeekFromEpochDay(epochDay),
                minuteOfDay = minuteOfDay,
                millisOfDay = minuteOfDay * 60_000L + second * 1000L + millisecond,
                timeText = String.format(Locale.ROOT, "%02d:%02d", hour, minute),
                dateText = EpochDayUtils.formatIsoDate(epochDay),
            )
        }
    }
}

object TodayScheduleCalculator {
    private const val MILLIS_PER_MINUTE = 60_000L
    private const val DAYS_PER_WEEK = 7L

    fun calculate(
        semester: Semester?,
        current: ScheduleProfileWithPeriods?,
        matchedByDate: Boolean,
        courses: List<Course>,
        slots: List<TimeSlot>,
        now: NowSnapshot,
        selectedWeek: Int?,
        selectedTab: TodayTab,
    ): TodayUiState {
        val todayTitle = "${now.dateText} ${weekdayLabel(now.dayOfWeek)}"
        val baseState = TodayUiState(
            isLoading = false,
            selectedTab = selectedTab,
            todayTitleText = todayTitle,
            nowTimeText = now.timeText,
        )

        if (semester == null) {
            return baseState.copy(
                phase = TodayScreenPhase.NO_SEMESTER,
                phaseTitle = "尚未设置学期",
                phaseDetail = "请先到「设置 → 学期设置」填写开学日期与总周数。",
            )
        }

        val status = SemesterCalculator.status(semester, now.epochDay)
        val weekInfo = status.currentWeek?.let { week ->
            "第${week}周 · ${parityLabel(week)}"
        }.orEmpty()
        val withSemester = baseState.copy(
            semesterStatus = status,
            currentWeek = status.currentWeek,
            currentWeekText = weekInfo,
        )

        if (status.phase == SemesterPhase.NOT_STARTED) {
            return withSemester.copy(
                phase = TodayScreenPhase.NOT_STARTED,
                phaseTitle = "未开学",
                phaseDetail = status.detailText,
            )
        }
        if (status.phase == SemesterPhase.FINISHED) {
            return withSemester.copy(
                phase = TodayScreenPhase.FINISHED,
                phaseTitle = "学期已结束",
                phaseDetail = status.detailText,
            )
        }

        val currentWeek = status.currentWeek ?: 1
        val profile = current?.profile
        if (current == null || profile == null) {
            return withSemester.copy(
                phase = TodayScreenPhase.NO_PROFILE,
                phaseTitle = "暂无生效作息方案",
                phaseDetail = "当前没有可用的作息方案，请到「设置 → 作息方案」新建或激活一套方案。",
            )
        }

        val regularPeriods = current.periods
            .filter { it.category == SchedulePeriodCategory.REGULAR && it.periodNumber != null }
            .sortedBy { it.periodNumber }
        val periodByNumber = regularPeriods.associateBy { it.periodNumber!! }
        val courseById = courses.associateBy { it.id }

        val todayDetails = slots
            .asSequence()
            .filter { it.dayOfWeek == now.dayOfWeek && isSlotActiveInWeek(it, currentWeek) }
            .mapNotNull { slot ->
                buildCourseDetail(
                    slot = slot,
                    course = courseById[slot.courseId],
                    periodByNumber = periodByNumber,
                    weekNumber = currentWeek,
                )
            }
            .sortedWith(
                compareBy<CourseDetail> { it.startMinuteOfDay }
                    .thenBy { it.endMinuteOfDay }
                    .thenBy { it.courseName }
                    .thenBy { it.slotId },
            )
            .toList()

        val nowMillisOfDay = now.millisOfDay
        val ongoingIds = todayDetails
            .filter { detail ->
                nowMillisOfDay >= detail.startMinuteOfDay * MILLIS_PER_MINUTE &&
                    nowMillisOfDay < detail.endMinuteOfDay * MILLIS_PER_MINUTE
            }
            .map { it.slotId }
            .toSet()
        val nextDetail = todayDetails.firstOrNull { detail ->
            detail.startMinuteOfDay * MILLIS_PER_MINUTE > nowMillisOfDay
        }
        val nextId = nextDetail?.slotId

        val todayItems = todayDetails.map { detail ->
            val statusCode = when {
                detail.slotId in ongoingIds -> TodayCourseStatus.ONGOING
                detail.slotId == nextId -> TodayCourseStatus.NEXT
                detail.endMinuteOfDay * MILLIS_PER_MINUTE <= nowMillisOfDay -> TodayCourseStatus.FINISHED
                else -> TodayCourseStatus.UPCOMING
            }
            TodayCourseItem(detail = detail, status = statusCode)
        }

        val ongoingCourse = todayItems.firstOrNull { it.status == TodayCourseStatus.ONGOING }
        val nextCourse = todayItems.firstOrNull { it.status == TodayCourseStatus.NEXT }
        val minutesUntilNext = nextCourse?.let { item ->
            val remainingMillis = item.detail.startMinuteOfDay * MILLIS_PER_MINUTE - nowMillisOfDay
            ((remainingMillis + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE).toInt().coerceAtLeast(1)
        }

        val todaySummary = when {
            todayItems.isEmpty() ->
                "第${currentWeek}周 · ${parityLabel(currentWeek)} · ${weekdayLabel(now.dayOfWeek)} 没有课程安排"
            else ->
                "共 ${todayItems.size} 节课 · 第${currentWeek}周 · ${parityLabel(currentWeek)}"
        }

        val weekView = buildWeekView(
            semester = semester,
            currentWeek = currentWeek,
            selectedWeek = (selectedWeek ?: currentWeek).coerceIn(1, semester.totalWeeks),
            now = now,
            periodByNumber = periodByNumber,
            regularPeriods = regularPeriods,
            slots = slots,
            courseById = courseById,
            ongoingIds = ongoingIds,
            nextId = nextId,
        )

        return withSemester.copy(
            phase = TodayScreenPhase.ACTIVE,
            profileName = profile.name,
            matchedByDate = matchedByDate,
            todayCourses = todayItems,
            ongoingCourse = ongoingCourse,
            nextCourse = nextCourse,
            minutesUntilNext = minutesUntilNext,
            todayCoursesSummary = todaySummary,
            weekView = weekView,
        )
    }

    fun isSlotActiveInWeek(slot: TimeSlot, week: Int): Boolean {
        if (week <= 0) return false
        return when (slot.weekType) {
            WeekType.ALL -> week in slot.startWeek..slot.endWeek
            WeekType.ODD -> week in slot.startWeek..slot.endWeek && week % 2 == 1
            WeekType.EVEN -> week in slot.startWeek..slot.endWeek && week % 2 == 0
            WeekType.CUSTOM -> slot.customWeeks.contains(week)
        }
    }

    private fun buildWeekView(
        semester: Semester,
        currentWeek: Int,
        selectedWeek: Int,
        now: NowSnapshot,
        periodByNumber: Map<Int, SchedulePeriod>,
        regularPeriods: List<SchedulePeriod>,
        slots: List<TimeSlot>,
        courseById: Map<Long, Course>,
        ongoingIds: Set<Long>,
        nextId: Long?,
    ): WeekViewState {
        val weekStartEpochDay = semester.startDateEpochDay + (selectedWeek - 1) * DAYS_PER_WEEK
        val semesterStartWeekday = dayOfWeekFromEpochDay(semester.startDateEpochDay)
        val isViewingCurrentWeek = selectedWeek == currentWeek

        val dayHeaders = (1..7).map { dayOfWeek ->
            val offset = positiveModulo(dayOfWeek - semesterStartWeekday, 7)
            val dateEpochDay = weekStartEpochDay + offset
            WeekDayHeader(
                dayOfWeek = dayOfWeek,
                dayLabel = weekdayLabel(dayOfWeek),
                dateText = formatShortDate(dateEpochDay),
                isToday = isViewingCurrentWeek && dayOfWeek == now.dayOfWeek,
            )
        }

        val weekPeriods = regularPeriods.map { period ->
            WeekPeriodAxis(
                periodNumber = period.periodNumber ?: 0,
                startTimeText = ScheduleTimeFormatter.format(period.startMinuteOfDay),
                endTimeText = ScheduleTimeFormatter.format(period.endMinuteOfDay),
            )
        }

        val blocks = slots
            .asSequence()
            .filter { isSlotActiveInWeek(it, selectedWeek) }
            .mapNotNull { slot ->
                buildCourseDetail(
                    slot = slot,
                    course = courseById[slot.courseId],
                    periodByNumber = periodByNumber,
                    weekNumber = selectedWeek,
                )
            }
            .sortedWith(
                compareBy<CourseDetail> { it.dayOfWeek }
                    .thenBy { it.startPeriod }
                    .thenBy { it.endPeriod }
                    .thenBy { it.courseName }
                    .thenBy { it.slotId },
            )
            .map { detail ->
                val isTodayBlock = isViewingCurrentWeek && detail.dayOfWeek == now.dayOfWeek
                WeekCourseBlock(
                    detail = detail,
                    isOngoing = isTodayBlock && detail.slotId in ongoingIds,
                    isNext = isTodayBlock && detail.slotId == nextId,
                )
            }
            .toList()

        return WeekViewState(
            weekNumber = selectedWeek,
            parityLabel = parityLabel(selectedWeek),
            weekTitle = "第${selectedWeek}周",
            dateRangeText = "${formatShortDate(weekStartEpochDay)} – ${formatShortDate(weekStartEpochDay + 6)}",
            totalWeeks = semester.totalWeeks,
            currentWeek = currentWeek,
            isCurrentWeek = isViewingCurrentWeek,
            canGoPrevious = selectedWeek > 1,
            canGoNext = selectedWeek < semester.totalWeeks,
            dayHeaders = dayHeaders,
            periods = weekPeriods,
            blocks = blocks,
            todayColumnDayOfWeek = if (isViewingCurrentWeek) now.dayOfWeek else null,
        )
    }

    private fun buildCourseDetail(
        slot: TimeSlot,
        course: Course?,
        periodByNumber: Map<Int, SchedulePeriod>,
        weekNumber: Int,
    ): CourseDetail? {
        if (course == null) return null
        if (slot.dayOfWeek !in 1..7) return null
        if (slot.startPeriod !in 1..24 || slot.endPeriod !in 1..24) return null
        if (slot.startPeriod > slot.endPeriod) return null

        val startPeriod = periodByNumber[slot.startPeriod] ?: return null
        val endPeriod = periodByNumber[slot.endPeriod] ?: return null
        if (endPeriod.endMinuteOfDay <= startPeriod.startMinuteOfDay) return null

        return CourseDetail(
            slotId = slot.id,
            courseId = course.id,
            courseName = course.name,
            teacher = course.teacher,
            location = course.location,
            colorHex = course.colorHex,
            dayOfWeek = slot.dayOfWeek,
            startPeriod = slot.startPeriod,
            endPeriod = slot.endPeriod,
            startMinuteOfDay = startPeriod.startMinuteOfDay,
            endMinuteOfDay = endPeriod.endMinuteOfDay,
            weekType = slot.weekType,
            startWeek = slot.startWeek,
            endWeek = slot.endWeek,
            customWeeks = slot.customWeeks,
            weekText = "第${weekNumber}周 · ${parityLabel(weekNumber)}",
        )
    }
}

fun weekdayLabel(dayOfWeek: Int): String = when (dayOfWeek) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    7 -> "周日"
    else -> "周$dayOfWeek"
}

fun parityLabel(week: Int): String = if (week % 2 == 1) "单周" else "双周"

fun dayOfWeekFromEpochDay(epochDay: Long): Int =
    (((epochDay + 3) % 7 + 7) % 7 + 1).toInt()

private fun formatShortDate(epochDay: Long): String =
    EpochDayUtils.formatIsoDate(epochDay).substring(5).replace('-', '/')

private fun positiveModulo(value: Int, modulo: Int): Int =
    ((value % modulo) + modulo) % modulo