package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.CourseDao
import com.yifang.timetable.data.model.Course
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class OfflineCourseRepository @Inject constructor(
    private val courseDao: CourseDao,
) : CourseRepository {
    override fun observeByProfile(profileId: Long): Flow<List<Course>> =
        courseDao.observeByProfile(profileId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Long): Course? =
        courseDao.getById(id)?.toDomain()

    override suspend fun countBySemester(semesterId: Long, isCustom: Boolean): Int =
        courseDao.countBySemester(semesterId, isCustom)

    override suspend fun save(course: Course): Long =
        courseDao.upsert(course.toEntity())

    override suspend fun deleteById(id: Long) {
        courseDao.deleteById(id)
    }
}