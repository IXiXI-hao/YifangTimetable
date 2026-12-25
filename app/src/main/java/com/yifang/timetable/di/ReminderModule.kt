package com.yifang.timetable.di

import com.yifang.timetable.data.repository.CourseReminderRepository
import com.yifang.timetable.data.repository.OfflineCourseReminderRepository
import com.yifang.timetable.data.repository.OfflineReminderTaskRepository
import com.yifang.timetable.data.repository.ReminderTaskRepository
import com.yifang.timetable.feature.reminder.scheduler.AndroidReminderScheduler
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {
    @Binds
    abstract fun bindReminderTaskRepository(
        impl: OfflineReminderTaskRepository,
    ): ReminderTaskRepository

    @Binds
    abstract fun bindCourseReminderRepository(
        impl: OfflineCourseReminderRepository,
    ): CourseReminderRepository

    @Binds
    abstract fun bindReminderScheduler(
        impl: AndroidReminderScheduler,
    ): ReminderScheduler
}