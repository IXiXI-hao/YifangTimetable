package com.yifang.timetable.data.local

internal object SeedData {
    const val SEMESTER_FALL_2026_ID = 1L
    const val SEMESTER_SPRING_2027_ID = 2L
    const val PROFILE_FALL_2026_ID = 1L
    const val PROFILE_SPRING_2027_ID = 2L
    const val PROFILE_SELF_STUDY_ID = 3L

    val semesters = listOf(
        SemesterEntity(
            id = SEMESTER_FALL_2026_ID,
            name = "2026-2027 秋季学期",
            startDateEpochDay = 20703L,
            totalWeeks = 20,
            isActive = true,
        ),
        SemesterEntity(
            id = SEMESTER_SPRING_2027_ID,
            name = "2026-2027 春季学期",
            startDateEpochDay = 20871L,
            totalWeeks = 20,
            isActive = false,
        ),
    )

    val scheduleProfiles = listOf(
        ScheduleProfileEntity(
            id = PROFILE_FALL_2026_ID,
            semesterId = SEMESTER_FALL_2026_ID,
            name = "默认课表",
            effectiveFromEpochDay = 20703L,
            effectiveToEpochDay = 20842L,
            defaultClassMinutes = 45,
            breakMinutes = 10,
            totalPeriods = 12,
            isActive = true,
        ),
        ScheduleProfileEntity(
            id = PROFILE_SPRING_2027_ID,
            semesterId = SEMESTER_SPRING_2027_ID,
            name = "默认课表",
            effectiveFromEpochDay = 20871L,
            effectiveToEpochDay = 21010L,
            defaultClassMinutes = 45,
            breakMinutes = 10,
            totalPeriods = 12,
            isActive = true,
        ),
        ScheduleProfileEntity(
            id = PROFILE_SELF_STUDY_ID,
            semesterId = SEMESTER_FALL_2026_ID,
            name = "自习作息",
            effectiveFromEpochDay = null,
            effectiveToEpochDay = null,
            defaultClassMinutes = 40,
            breakMinutes = 5,
            totalPeriods = 8,
            isActive = false,
        ),
    )

    val courses = listOf(
        CourseEntity(
            id = 1L,
            profileId = PROFILE_FALL_2026_ID,
            name = "高等数学",
            teacher = "张老师",
            location = "教学楼 A-203",
            colorHex = "#4F6BED",
        ),
        CourseEntity(
            id = 2L,
            profileId = PROFILE_FALL_2026_ID,
            name = "大学英语",
            teacher = "李老师",
            location = "教学楼 B-105",
            colorHex = "#E07A5F",
        ),
        CourseEntity(
            id = 3L,
            profileId = PROFILE_FALL_2026_ID,
            name = "数据结构",
            teacher = "王老师",
            location = "实验楼 C-302",
            colorHex = "#3D9970",
        ),
    )

    val timeSlots = listOf(
        TimeSlotEntity(
            id = 1L,
            courseId = 1L,
            dayOfWeek = 1,
            startPeriod = 1,
            endPeriod = 2,
            startWeek = 1,
            endWeek = 16,
            weekType = "ALL",
        ),
        TimeSlotEntity(
            id = 2L,
            courseId = 1L,
            dayOfWeek = 3,
            startPeriod = 3,
            endPeriod = 4,
            startWeek = 1,
            endWeek = 16,
            weekType = "ALL",
        ),
        TimeSlotEntity(
            id = 3L,
            courseId = 2L,
            dayOfWeek = 2,
            startPeriod = 3,
            endPeriod = 4,
            startWeek = 1,
            endWeek = 16,
            weekType = "ALL",
        ),
        TimeSlotEntity(
            id = 4L,
            courseId = 2L,
            dayOfWeek = 4,
            startPeriod = 7,
            endPeriod = 8,
            startWeek = 1,
            endWeek = 15,
            weekType = "ODD",
        ),
        TimeSlotEntity(
            id = 5L,
            courseId = 3L,
            dayOfWeek = 2,
            startPeriod = 5,
            endPeriod = 6,
            startWeek = 1,
            endWeek = 16,
            weekType = "ALL",
        ),
        TimeSlotEntity(
            id = 6L,
            courseId = 3L,
            dayOfWeek = 5,
            startPeriod = 5,
            endPeriod = 6,
            startWeek = 2,
            endWeek = 16,
            weekType = "EVEN",
        ),
    )
}