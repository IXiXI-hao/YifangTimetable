package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.CourseEntity
import com.yifang.timetable.data.local.CourseReminderEntity
import com.yifang.timetable.data.local.HomeworkNoteEntity
import com.yifang.timetable.data.local.ReminderTaskEntity
import com.yifang.timetable.data.local.SchedulePeriodEntity
import com.yifang.timetable.data.local.ScheduleProfileEntity
import com.yifang.timetable.data.local.SemesterEntity
import com.yifang.timetable.data.local.TimeSlotEntity
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.CourseReminder
import com.yifang.timetable.data.model.HomeworkNote
import com.yifang.timetable.data.model.ReminderTask
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleProfile
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.model.WeekType

internal fun SemesterEntity.toDomain() = Semester(
    id = id,
    name = name,
    startDateEpochDay = startDateEpochDay,
    totalWeeks = totalWeeks,
    isActive = isActive,
    manualCurrentWeek = manualCurrentWeek,
    isArchived = isArchived,
    archivedAtEpochDay = archivedAtEpochDay,
)

internal fun Semester.toEntity() = SemesterEntity(
    id = id,
    name = name,
    startDateEpochDay = startDateEpochDay,
    totalWeeks = totalWeeks,
    isActive = isActive,
    manualCurrentWeek = manualCurrentWeek,
    isArchived = isArchived,
    archivedAtEpochDay = archivedAtEpochDay,
)

internal fun ScheduleProfileEntity.toDomain() = ScheduleProfile(
    id = id,
    semesterId = semesterId,
    name = name,
    effectiveFromEpochDay = effectiveFromEpochDay,
    effectiveToEpochDay = effectiveToEpochDay,
    defaultClassMinutes = defaultClassMinutes,
    breakMinutes = breakMinutes,
    totalPeriods = totalPeriods,
    isActive = isActive,
)

internal fun ScheduleProfile.toEntity() = ScheduleProfileEntity(
    id = id,
    semesterId = semesterId,
    name = name,
    effectiveFromEpochDay = effectiveFromEpochDay,
    effectiveToEpochDay = effectiveToEpochDay,
    defaultClassMinutes = defaultClassMinutes,
    breakMinutes = breakMinutes,
    totalPeriods = totalPeriods,
    isActive = isActive,
)

internal fun SchedulePeriodEntity.toDomain() = SchedulePeriod(
    id = id,
    profileId = profileId,
    periodKey = periodKey,
    category = SchedulePeriodCategory.entries.firstOrNull { it.name == category }
        ?: SchedulePeriodCategory.REGULAR,
    periodNumber = periodNumber,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    isOverridden = isOverridden,
)

internal fun SchedulePeriod.toEntity() = SchedulePeriodEntity(
    id = id,
    profileId = profileId,
    periodKey = periodKey,
    category = category.name,
    periodNumber = periodNumber,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    isOverridden = isOverridden,
)

internal fun CourseEntity.toDomain() = Course(
    id = id,
    profileId = profileId,
    name = name,
    teacher = teacher,
    location = location,
    colorHex = colorHex,
    isCustom = isCustom,
)

internal fun Course.toEntity() = CourseEntity(
    id = id,
    profileId = profileId,
    name = name,
    teacher = teacher,
    location = location,
    colorHex = colorHex,
    isCustom = isCustom,
)

internal fun TimeSlotEntity.toDomain(): TimeSlot {
    val storedWeekType = weekType
    return TimeSlot(
        id = id,
        courseId = courseId,
        dayOfWeek = dayOfWeek,
        startPeriod = startPeriod,
        endPeriod = endPeriod,
        startWeek = startWeek,
        endWeek = endWeek,
        weekType = WeekType.entries.firstOrNull { it.name == storedWeekType } ?: WeekType.ALL,
        customWeeks = parseCustomWeeks(customWeeks),
    )
}

internal fun TimeSlot.toEntity() = TimeSlotEntity(
    id = id,
    courseId = courseId,
    dayOfWeek = dayOfWeek,
    startPeriod = startPeriod,
    endPeriod = endPeriod,
    startWeek = startWeek,
    endWeek = endWeek,
    weekType = weekType.name,
    customWeeks = customWeeks.distinct().sorted().joinToString(","),
)

internal fun ReminderTaskEntity.toDomain() = ReminderTask(
    id = id,
    title = title,
    targetWeek = targetWeek,
    targetWeekday = targetWeekday,
    offsetDays = offsetDays,
    remindTime = remindTime,
    enabled = enabled,
    courseId = courseId,
)

internal fun ReminderTask.toEntity() = ReminderTaskEntity(
    id = id,
    title = title,
    targetWeek = targetWeek,
    targetWeekday = targetWeekday,
    offsetDays = offsetDays,
    remindTime = remindTime,
    enabled = enabled,
    courseId = courseId,
)

internal fun CourseReminderEntity.toDomain() = CourseReminder(
    id = id,
    courseId = courseId,
    offsetMinutes = offsetMinutes,
    enabled = enabled,
)

internal fun CourseReminder.toEntity() = CourseReminderEntity(
    id = id,
    courseId = courseId,
    offsetMinutes = offsetMinutes,
    enabled = enabled,
)

internal fun HomeworkNoteEntity.toDomain() = HomeworkNote(
    id = id,
    courseId = courseId,
    courseName = courseName,
    noteDateEpochDay = noteDateEpochDay,
    content = content,
    imagePaths = imagePaths,
    remindAtEpochMillis = remindAtEpochMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
)

internal fun HomeworkNote.toEntity() = HomeworkNoteEntity(
    id = id,
    courseId = courseId,
    courseName = courseName,
    noteDateEpochDay = noteDateEpochDay,
    content = content,
    imagePaths = imagePaths,
    remindAtEpochMillis = remindAtEpochMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
)

private fun parseCustomWeeks(value: String): List<Int> =
    value.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..30 }
        .distinct()
        .sorted()