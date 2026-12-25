@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.yifang.timetable.data.payload

import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.NormalizedWeekPattern
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.ScheduleTimeFormatter
import com.yifang.timetable.data.model.SemesterCalculator
import com.yifang.timetable.data.model.SemesterPhase
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive

/**
 * 由 Repository Flow 驱动的今日课程数据源：
 * 学期 / 作息方案 / 课程 / 时间段任一变化，或本地日期跨天时，都会重新产出 payload。
 */
@Singleton
class TodayCoursesPayloadProvider @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
) {
    fun observeTodayCourses(): Flow<TodayCoursesPayload> =
        observeTodayEpochDay()
            .flatMapLatest { todayEpochDay -> observePayloadForDay(todayEpochDay) }
            .distinctUntilChanged()

    /**
     * 供 WorkManager 跨天任务在进程冷启动时一次性重算。
     */
    suspend fun buildTodayCourses(
        nowMillis: Long = System.currentTimeMillis(),
    ): TodayCoursesPayload {
        val todayEpochDay = EpochDayUtils.todayEpochDay(nowMillis)
        return observePayloadForDay(todayEpochDay).first()
    }

    private fun observePayloadForDay(todayEpochDay: Long): Flow<TodayCoursesPayload> =
        semesterRepository.observeActive().flatMapLatest { semester ->
            if (semester == null) {
                return@flatMapLatest flowOf(
                    TodayCoursesPayloadCalculator.empty(todayEpochDay, currentWeek = null),
                )
            }

            val status = SemesterCalculator.status(semester, todayEpochDay)
            val currentWeek = status.currentWeek
            if (status.phase != SemesterPhase.IN_PROGRESS || currentWeek == null) {
                return@flatMapLatest flowOf(
                    TodayCoursesPayloadCalculator.empty(todayEpochDay, currentWeek = null),
                )
            }

            scheduleProfileRepository
                .observeCurrent(semester.id, todayEpochDay)
                .flatMapLatest { current ->
                    if (current == null) {
                        return@flatMapLatest flowOf(
                            TodayCoursesPayloadCalculator.empty(todayEpochDay, currentWeek),
                        )
                    }
                    combine(
                        courseRepository.observeByProfile(current.profile.id),
                        timeSlotRepository.observeByProfile(current.profile.id),
                    ) { courses, slots ->
                        TodayCoursesPayloadCalculator.calculate(
                            todayEpochDay = todayEpochDay,
                            currentWeek = currentWeek,
                            current = current,
                            courses = courses,
                            slots = slots,
                        )
                    }
                }
        }

    private fun observeTodayEpochDay(): Flow<Long> = flow {
        while (currentCoroutineContext().isActive) {
            val nowMillis = System.currentTimeMillis()
            emit(EpochDayUtils.todayEpochDay(nowMillis))
            delay(
                (millisUntilNextLocalMidnight(nowMillis) + MIDNIGHT_TICK_BUFFER_MILLIS)
                    .coerceAtLeast(MIN_TICK_DELAY_MILLIS),
            )
        }
    }.distinctUntilChanged()

    private companion object {
        const val MIDNIGHT_TICK_BUFFER_MILLIS = 500L
        const val MIN_TICK_DELAY_MILLIS = 1_000L

        fun millisUntilNextLocalMidnight(
            nowMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault(),
        ): Long {
            val nextMidnight = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return (nextMidnight.timeInMillis - nowMillis).coerceAtLeast(0L)
        }
    }
}

internal object TodayCoursesPayloadCalculator {
    fun empty(todayEpochDay: Long, currentWeek: Int?): TodayCoursesPayload =
        TodayCoursesPayload(
            date = EpochDayUtils.formatIsoDate(todayEpochDay),
            weekday = dayOfWeekFromEpochDay(todayEpochDay),
            currentWeek = currentWeek,
            courses = emptyList(),
        )

    fun calculate(
        todayEpochDay: Long,
        currentWeek: Int?,
        current: ScheduleProfileWithPeriods?,
        courses: List<Course>,
        slots: List<TimeSlot>,
    ): TodayCoursesPayload {
        val date = EpochDayUtils.formatIsoDate(todayEpochDay)
        val weekday = dayOfWeekFromEpochDay(todayEpochDay)
        if (currentWeek == null || current == null) {
            return TodayCoursesPayload(date, weekday, currentWeek, emptyList())
        }

        val regularPeriods = current.periods
            .filter { it.category == SchedulePeriodCategory.REGULAR && it.periodNumber != null }
            .sortedBy { it.periodNumber }
        val periodByNumber = regularPeriods.associateBy { it.periodNumber!! }
        val courseById = courses.associateBy { it.id }

        val candidates = slots
            .asSequence()
            .filter { it.dayOfWeek == weekday && isSlotActiveInWeek(it, currentWeek) }
            .mapNotNull { slot ->
                buildCandidate(slot, courseById[slot.courseId], periodByNumber)
            }
            .sortedBy { it.slotId }
            .distinctBy { it.dedupKey }
            .sortedWith(
                compareBy<Candidate> { it.startMinuteOfDay }
                    .thenBy { it.endMinuteOfDay }
                    .thenBy { it.course.name }
                    .thenBy { it.slotId },
            )
            .map { it.course }
            .toList()

        return TodayCoursesPayload(
            date = date,
            weekday = weekday,
            currentWeek = currentWeek,
            courses = candidates,
        )
    }

    private fun buildCandidate(
        slot: TimeSlot,
        course: Course?,
        periodByNumber: Map<Int, SchedulePeriod>,
    ): Candidate? {
        if (course == null) return null
        if (slot.dayOfWeek !in 1..7) return null
        if (slot.startPeriod !in 1..24 || slot.endPeriod !in 1..24) return null
        if (slot.startPeriod > slot.endPeriod) return null

        val startPeriod = periodByNumber[slot.startPeriod] ?: return null
        val endPeriod = periodByNumber[slot.endPeriod] ?: return null
        if (endPeriod.endMinuteOfDay <= startPeriod.startMinuteOfDay) return null

        val pattern = NormalizedWeekPattern.from(
            weekType = slot.weekType,
            startWeek = slot.startWeek,
            endWeek = slot.endWeek,
            customWeeks = slot.customWeeks,
        )
        val dedupKey = DedupKey(
            normalizedName = course.name.trim().lowercase(Locale.ROOT),
            dayOfWeek = slot.dayOfWeek,
            startPeriod = slot.startPeriod,
            endPeriod = slot.endPeriod,
            weekPattern = pattern.canonical(),
        )
        val payload = TodayCoursePayload(
            name = course.name.trim(),
            startTime = ScheduleTimeFormatter.format(startPeriod.startMinuteOfDay),
            endTime = ScheduleTimeFormatter.format(endPeriod.endMinuteOfDay),
            room = course.location?.trim().orEmpty(),
            periodIndex = slot.startPeriod,
        )
        return Candidate(
            slotId = slot.id,
            startMinuteOfDay = startPeriod.startMinuteOfDay,
            endMinuteOfDay = endPeriod.endMinuteOfDay,
            dedupKey = dedupKey,
            course = payload,
        )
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

    private fun dayOfWeekFromEpochDay(epochDay: Long): Int =
        (((epochDay + 3) % 7 + 7) % 7 + 1).toInt()

    private data class DedupKey(
        val normalizedName: String,
        val dayOfWeek: Int,
        val startPeriod: Int,
        val endPeriod: Int,
        val weekPattern: String,
    )

    private data class Candidate(
        val slotId: Long,
        val startMinuteOfDay: Int,
        val endMinuteOfDay: Int,
        val dedupKey: DedupKey,
        val course: TodayCoursePayload,
    )
}