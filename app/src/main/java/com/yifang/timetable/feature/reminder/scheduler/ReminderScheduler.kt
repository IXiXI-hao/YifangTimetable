package com.yifang.timetable.feature.reminder.scheduler

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

enum class ReminderKind {
    HOMEWORK,
    COURSE,
    TEST,
    HOMEWORK_NOTE,
}

data class ReminderDispatch(
    val kind: ReminderKind,
    val reminderId: Long,
    val triggerAtMillis: Long,
)

data class ScheduleResult(
    val scheduledHomeworkCount: Int,
    val scheduledCourseCount: Int,
    val skippedExpiredCount: Int,
    val exactAlarmUsed: Boolean,
    val scheduledNoteCount: Int = 0,
)

interface ReminderScheduler {
    fun isExactAlarmAllowed(): Boolean

    suspend fun rescheduleAll(): ScheduleResult

    suspend fun rescheduleCourseReminder(courseReminderId: Long, afterMillis: Long)

    suspend fun scheduleTestReminder(delayMillis: Long = 5_000L)

    suspend fun handleReminder(dispatch: ReminderDispatch)

    suspend fun performFallbackCheck()

    fun ensureFallbackWork()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun reminderScheduler(): ReminderScheduler
}