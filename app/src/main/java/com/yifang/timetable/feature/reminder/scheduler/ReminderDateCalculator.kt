package com.yifang.timetable.feature.reminder.scheduler

import com.yifang.timetable.data.model.CourseReminder
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleTimeFormatter
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.model.WeekType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class HomeworkTrigger(
    val triggerEpochDay: Long,
    val triggerAtMillis: Long,
    val triggerDateText: String,
    val triggerWeekdayText: String,
    val triggerDateTimeText: String,
    val isExpired: Boolean,
)

data class CourseTrigger(
    val reminderId: Long,
    val courseId: Long,
    val slotId: Long,
    val weekNumber: Int,
    val classDateEpochDay: Long,
    val classStartMillis: Long,
    val triggerAtMillis: Long,
    val triggerEpochDay: Long,
    val classDateText: String,
    val classStartTimeText: String,
    val triggerDateText: String,
    val triggerTimeText: String,
    val triggerDateTimeText: String,
)

object ReminderDateCalculator {
    private val remindTimeRegex = Regex("""^([01]?\d|2[0-3]):([0-5]\d)$""")
    private const val MILLIS_PER_MINUTE = 60_000L
    private const val DAYS_PER_WEEK = 7L

    fun parseRemindTime(text: String): Int? {
        val match = remindTimeRegex.matchEntire(text.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        return hour * 60 + minute
    }

    fun normalizeRemindTime(text: String): String? {
        val minuteOfDay = parseRemindTime(text) ?: return null
        return String.format(Locale.ROOT, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)
    }

    /**
     * 作业提醒触发日：
     * startDate + (targetWeek - 1) * 7 + (targetWeekday - 1) - offsetDays
     * 使用 epochDay 做纯日期加减，跨月、跨周、跨学期自动成立。
     */
    fun homeworkTriggerEpochDay(
        startDateEpochDay: Long,
        targetWeek: Int,
        targetWeekday: Int,
        offsetDays: Int,
    ): Long = startDateEpochDay +
        (targetWeek - 1).toLong() * DAYS_PER_WEEK +
        (targetWeekday - 1).toLong() -
        offsetDays.toLong()

    fun homeworkTrigger(
        startDateEpochDay: Long,
        targetWeek: Int,
        targetWeekday: Int,
        offsetDays: Int,
        remindTime: String,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): HomeworkTrigger? {
        val minuteOfDay = parseRemindTime(remindTime) ?: return null
        if (targetWeek !in 1..30 || targetWeekday !in 1..7 || offsetDays < 0) return null
        val normalizedTime = String.format(Locale.ROOT, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)
        val triggerEpochDay = homeworkTriggerEpochDay(
            startDateEpochDay = startDateEpochDay,
            targetWeek = targetWeek,
            targetWeekday = targetWeekday,
            offsetDays = offsetDays,
        )
        val triggerAtMillis = localDateTimeToMillis(triggerEpochDay, minuteOfDay, timeZone)
        val todayEpochDay = EpochDayUtils.todayEpochDay(nowMillis, timeZone)
        val weekday = weekdayLabel(dayOfWeekFromEpochDay(triggerEpochDay))
        val date = EpochDayUtils.formatIsoDate(triggerEpochDay)
        return HomeworkTrigger(
            triggerEpochDay = triggerEpochDay,
            triggerAtMillis = triggerAtMillis,
            triggerDateText = date,
            triggerWeekdayText = weekday,
            triggerDateTimeText = "$date $weekday $normalizedTime",
            isExpired = triggerEpochDay < todayEpochDay || triggerAtMillis <= nowMillis,
        )
    }

    fun nextCourseTrigger(
        reminder: CourseReminder,
        slots: List<TimeSlot>,
        periods: List<SchedulePeriod>,
        semester: Semester,
        afterMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): CourseTrigger? = buildCourseTriggers(
        reminder = reminder,
        slots = slots,
        periods = periods,
        semester = semester,
        timeZone = timeZone,
    ).firstOrNull { it.triggerAtMillis > afterMillis }

    fun courseTriggersInRange(
        reminder: CourseReminder,
        slots: List<TimeSlot>,
        periods: List<SchedulePeriod>,
        semester: Semester,
        fromMillisInclusive: Long,
        toMillisInclusive: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<CourseTrigger> = buildCourseTriggers(
        reminder = reminder,
        slots = slots,
        periods = periods,
        semester = semester,
        timeZone = timeZone,
    ).filter { it.triggerAtMillis in fromMillisInclusive..toMillisInclusive }

    fun localDateTimeToMillis(
        epochDay: Long,
        minuteOfDay: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val iso = EpochDayUtils.formatIsoDate(epochDay)
        val year = iso.substring(0, 4).toInt()
        val month = iso.substring(5, 7).toInt()
        val day = iso.substring(8, 10).toInt()
        val dayOffset = Math.floorDiv(minuteOfDay, MINUTES_PER_DAY)
        val minuteInDay = Math.floorMod(minuteOfDay, MINUTES_PER_DAY)
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, day, minuteInDay / 60, minuteInDay % 60, 0)
            add(Calendar.DAY_OF_MONTH, dayOffset)
        }.timeInMillis
    }

    fun formatMillisDateTime(
        millis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val epochDay = EpochDayUtils.toEpochDay(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
        )
        val date = EpochDayUtils.formatIsoDate(epochDay)
        val weekday = weekdayLabel(dayOfWeekFromEpochDay(epochDay))
        val time = String.format(
            Locale.ROOT,
            "%02d:%02d",
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
        )
        return "$date $weekday $time"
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

    fun dayOfWeekFromEpochDay(epochDay: Long): Int =
        (((epochDay + 3) % 7 + 7) % 7 + 1).toInt()

    private fun buildCourseTriggers(
        reminder: CourseReminder,
        slots: List<TimeSlot>,
        periods: List<SchedulePeriod>,
        semester: Semester,
        timeZone: TimeZone,
    ): List<CourseTrigger> {
        val regularPeriods = periods
            .filter { it.category == SchedulePeriodCategory.REGULAR && it.periodNumber != null }
            .associateBy { it.periodNumber!! }
        val courseSlots = slots.filter { it.courseId == reminder.courseId }
        if (courseSlots.isEmpty()) return emptyList()

        val semesterStartWeekday = dayOfWeekFromEpochDay(semester.startDateEpochDay)
        val totalWeeks = semester.totalWeeks.coerceAtLeast(1)
        val offsetMillis = reminder.offsetMinutes.coerceAtLeast(0) * MILLIS_PER_MINUTE
        val result = mutableListOf<CourseTrigger>()

        for (week in 1..totalWeeks) {
            val weekStartEpochDay = semester.startDateEpochDay + (week - 1) * DAYS_PER_WEEK
            for (slot in courseSlots) {
                if (!isSlotActiveInWeek(slot, week)) continue
                val startPeriod = regularPeriods[slot.startPeriod] ?: continue
                val weekdayOffset = positiveModulo(slot.dayOfWeek - semesterStartWeekday, 7)
                val classDateEpochDay = weekStartEpochDay + weekdayOffset
                val classStartMillis = localDateTimeToMillis(
                    epochDay = classDateEpochDay,
                    minuteOfDay = startPeriod.startMinuteOfDay,
                    timeZone = timeZone,
                )
                val triggerAtMillis = classStartMillis - offsetMillis
                val triggerCalendar = Calendar.getInstance(timeZone).apply {
                    timeInMillis = triggerAtMillis
                }
                val triggerEpochDay = EpochDayUtils.toEpochDay(
                    year = triggerCalendar.get(Calendar.YEAR),
                    month = triggerCalendar.get(Calendar.MONTH) + 1,
                    dayOfMonth = triggerCalendar.get(Calendar.DAY_OF_MONTH),
                )
                val classDateText = "${EpochDayUtils.formatIsoDate(classDateEpochDay)} " +
                    weekdayLabel(dayOfWeekFromEpochDay(classDateEpochDay))
                val triggerDateText = EpochDayUtils.formatIsoDate(triggerEpochDay)
                val triggerTimeText = String.format(
                    Locale.ROOT,
                    "%02d:%02d",
                    triggerCalendar.get(Calendar.HOUR_OF_DAY),
                    triggerCalendar.get(Calendar.MINUTE),
                )
                result += CourseTrigger(
                    reminderId = reminder.id,
                    courseId = reminder.courseId,
                    slotId = slot.id,
                    weekNumber = week,
                    classDateEpochDay = classDateEpochDay,
                    classStartMillis = classStartMillis,
                    triggerAtMillis = triggerAtMillis,
                    triggerEpochDay = triggerEpochDay,
                    classDateText = classDateText,
                    classStartTimeText = ScheduleTimeFormatter.format(startPeriod.startMinuteOfDay),
                    triggerDateText = triggerDateText,
                    triggerTimeText = triggerTimeText,
                    triggerDateTimeText = formatMillisDateTime(triggerAtMillis, timeZone),
                )
            }
        }
        return result.sortedWith(compareBy<CourseTrigger> { it.triggerAtMillis }.thenBy { it.slotId })
    }

    private fun isSlotActiveInWeek(slot: TimeSlot, week: Int): Boolean {
        if (week <= 0) return false
        return when (slot.weekType) {
            WeekType.ALL -> week in slot.startWeek..slot.endWeek
            WeekType.ODD -> week in slot.startWeek..slot.endWeek && week % 2 == 1
            WeekType.EVEN -> week in slot.startWeek..slot.endWeek && week % 2 == 0
            WeekType.CUSTOM -> slot.customWeeks.contains(week)
        }
    }

    private fun positiveModulo(value: Int, modulo: Int): Int =
        ((value % modulo) + modulo) % modulo

    private const val MINUTES_PER_DAY = 1440
}