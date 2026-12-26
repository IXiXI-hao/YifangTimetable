package com.yifang.timetable.di

import android.content.Context
import androidx.room.Room
import com.yifang.timetable.data.local.AppDatabase
import com.yifang.timetable.data.local.AppDatabaseMigrations
import com.yifang.timetable.data.local.CourseDao
import com.yifang.timetable.data.local.CourseReminderDao
import com.yifang.timetable.data.local.HomeworkNoteDao
import com.yifang.timetable.data.local.ReminderTaskDao
import com.yifang.timetable.data.local.SchedulePeriodDao
import com.yifang.timetable.data.local.ScheduleProfileDao
import com.yifang.timetable.data.local.SemesterDao
import com.yifang.timetable.data.local.TimeSlotDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase = Room.databaseBuilder(
        context = context,
        klass = AppDatabase::class.java,
        name = AppDatabase.NAME,
    ).addMigrations(
        AppDatabaseMigrations.MIGRATION_1_2,
        AppDatabaseMigrations.MIGRATION_2_3,
        AppDatabaseMigrations.MIGRATION_3_4,
        AppDatabaseMigrations.MIGRATION_4_5,
    ).build()

    @Provides
    fun provideSemesterDao(database: AppDatabase): SemesterDao = database.semesterDao()

    @Provides
    fun provideScheduleProfileDao(database: AppDatabase): ScheduleProfileDao =
        database.scheduleProfileDao()

    @Provides
    fun provideSchedulePeriodDao(database: AppDatabase): SchedulePeriodDao =
        database.schedulePeriodDao()

    @Provides
    fun provideCourseDao(database: AppDatabase): CourseDao = database.courseDao()

    @Provides
    fun provideTimeSlotDao(database: AppDatabase): TimeSlotDao = database.timeSlotDao()

    @Provides
    fun provideReminderTaskDao(database: AppDatabase): ReminderTaskDao =
        database.reminderTaskDao()

    @Provides
    fun provideCourseReminderDao(database: AppDatabase): CourseReminderDao =
        database.courseReminderDao()

    @Provides
    fun provideHomeworkNoteDao(database: AppDatabase): HomeworkNoteDao =
        database.homeworkNoteDao()
}