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
        HomeworkNoteEntity::class,
    ],
    version = 5,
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

    abstract fun homeworkNoteDao(): HomeworkNoteDao

    companion object {
        const val NAME = "yifang_timetable.db"
    }
}