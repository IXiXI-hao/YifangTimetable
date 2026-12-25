package com.yifang.timetable.data.model

data class ReminderTask(
    val id: Long = 0,
    val title: String,
    val targetWeek: Int,
    val targetWeekday: Int,
    val offsetDays: Int,
    val remindTime: String,
    val enabled: Boolean = true,
    val courseId: Long? = null,
)

data class CourseReminder(
    val id: Long = 0,
    val courseId: Long,
    val offsetMinutes: Int = DEFAULT_OFFSET_MINUTES,
    val enabled: Boolean = true,
) {
    companion object {
        const val DEFAULT_OFFSET_MINUTES = 15
    }
}