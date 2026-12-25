package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.TimeSlotDao
import com.yifang.timetable.data.model.TimeSlot
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class OfflineTimeSlotRepository @Inject constructor(
    private val timeSlotDao: TimeSlotDao,
) : TimeSlotRepository {
    override fun observeByCourse(courseId: Long): Flow<List<TimeSlot>> =
        timeSlotDao.observeByCourse(courseId).map { entities -> entities.map { it.toDomain() } }

    override fun observeByProfile(profileId: Long): Flow<List<TimeSlot>> =
        timeSlotDao.observeByProfile(profileId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Long): TimeSlot? =
        timeSlotDao.getById(id)?.toDomain()

    override suspend fun save(timeSlot: TimeSlot): Long =
        timeSlotDao.upsert(timeSlot.toEntity())

    override suspend fun deleteById(id: Long) {
        timeSlotDao.deleteById(id)
    }
}