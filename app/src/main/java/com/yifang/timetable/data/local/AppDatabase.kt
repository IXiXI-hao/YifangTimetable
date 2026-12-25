package com.yifang.timetable.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SemesterEntity::class,
        ScheduleProfileEntity::class,
        SchedulePeriodEntity::class,
        CourseEntity::class,
        TimeSlotEntity::class,
        ReminderTaskEntity::class,
        CourseReminderEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun semesterDao(): SemesterDao

    abstract fun scheduleProfileDao(): ScheduleProfileDao

    abstract fun schedulePeriodDao(): SchedulePeriodDao

    abstract fun courseDao(): CourseDao

    abstract fun timeSlotDao(): TimeSlotDao

    abstract fun reminderTaskDao(): ReminderTaskDao

    abstract fun courseReminderDao(): CourseReminderDao

    companion object {
        const val NAME = "yifang_timetable.db"
    }
}