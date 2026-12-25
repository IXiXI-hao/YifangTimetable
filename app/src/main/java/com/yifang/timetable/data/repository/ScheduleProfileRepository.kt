package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.ScheduleProfile
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import kotlinx.coroutines.flow.Flow

interface ScheduleProfileRepository {
    fun observeBySemester(semesterId: Long): Flow<List<ScheduleProfile>>

    fun observeBySemesterWithPeriods(semesterId: Long): Flow<List<ScheduleProfileWithPeriods>>

    fun observeCurrent(
        semesterId: Long,
        todayEpochDay: Long,
    ): Flow<ScheduleProfileWithPeriods?>

    fun observeActive(semesterId: Long): Flow<ScheduleProfile?>

    fun observePeriods(profileId: Long): Flow<List<SchedulePeriod>>

    suspend fun getById(id: Long): ScheduleProfile?

    suspend fun getPeriods(profileId: Long): List<SchedulePeriod>

    suspend fun save(profile: ScheduleProfile): Long

    suspend fun saveProfileWithPeriods(
        profile: ScheduleProfile,
        periods: List<SchedulePeriod>,
    ): Long

    suspend fun setActive(profileId: Long, active: Boolean)

    suspend fun deleteById(id: Long)
}