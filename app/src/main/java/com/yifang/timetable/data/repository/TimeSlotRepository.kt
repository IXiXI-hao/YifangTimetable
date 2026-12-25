package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.TimeSlot
import kotlinx.coroutines.flow.Flow

interface TimeSlotRepository {
    fun observeByCourse(courseId: Long): Flow<List<TimeSlot>>

    fun observeByProfile(profileId: Long): Flow<List<TimeSlot>>

    suspend fun getById(id: Long): TimeSlot?

    suspend fun save(timeSlot: TimeSlot): Long

    suspend fun deleteById(id: Long)
}