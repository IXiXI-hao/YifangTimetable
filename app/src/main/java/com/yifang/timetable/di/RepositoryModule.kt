package com.yifang.timetable.di

import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.HomeworkNoteRepository
import com.yifang.timetable.data.repository.MockTimetableMultimodalClient
import com.yifang.timetable.data.repository.OfflineCourseRepository
import com.yifang.timetable.data.repository.OfflineHomeworkNoteRepository
import com.yifang.timetable.data.repository.OfflineScheduleProfileRepository
import com.yifang.timetable.data.repository.OfflineSemesterRepository
import com.yifang.timetable.data.repository.OfflineTimeSlotRepository
import com.yifang.timetable.data.repository.OfflineTimetableImportRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import com.yifang.timetable.data.repository.TimetableImportRepository
import com.yifang.timetable.data.repository.TimetableMultimodalClient
import com.yifang.timetable.feature.settings.export.OfflineTimetableBackupRepository
import com.yifang.timetable.feature.settings.export.TimetableBackupRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindSemesterRepository(impl: OfflineSemesterRepository): SemesterRepository

    @Binds
    abstract fun bindScheduleProfileRepository(
        impl: OfflineScheduleProfileRepository,
    ): ScheduleProfileRepository

    @Binds
    abstract fun bindCourseRepository(impl: OfflineCourseRepository): CourseRepository

    @Binds
    abstract fun bindTimeSlotRepository(impl: OfflineTimeSlotRepository): TimeSlotRepository

    @Binds
    abstract fun bindTimetableImportRepository(
        impl: OfflineTimetableImportRepository,
    ): TimetableImportRepository

    // TODO: 接入真实多模态服务时，将 MockTimetableMultimodalClient 替换为真实实现即可；
    //  调用方 OfflineTimetableImportRepository / ImportViewModel 无需修改，API Key 不要写死在源码中。
    @Binds
    abstract fun bindTimetableMultimodalClient(
        impl: MockTimetableMultimodalClient,
    ): TimetableMultimodalClient

    @Binds
    abstract fun bindTimetableBackupRepository(
        impl: OfflineTimetableBackupRepository,
    ): TimetableBackupRepository

    @Binds
    abstract fun bindHomeworkNoteRepository(
        impl: OfflineHomeworkNoteRepository,
    ): HomeworkNoteRepository
}