package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.CourseReminderDao
import com.yifang.timetable.data.model.CourseReminder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface CourseReminderRepository {
    fun observeAll(): Flow<List<CourseReminder>>

    suspend fun getAll(): List<CourseReminder>

    suspend fun getEnabled(): List<CourseReminder>

    suspend fun getById(id: Long): CourseReminder?

    suspend fun getByCourseId(courseId: Long): CourseReminder?

    suspend fun save(reminder: CourseReminder): Long

    suspend fun deleteById(id: Long)

    suspend fun deleteByCourseId(courseId: Long)
}

@Singleton
class OfflineCourseReminderRepository @Inject constructor(
    private val courseReminderDao: CourseReminderDao,
) : CourseReminderRepository {
    override fun observeAll(): Flow<List<CourseReminder>> =
        courseReminderDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAll(): List<CourseReminder> =
        courseReminderDao.getAll().map { it.toDomain() }

    override suspend fun getEnabled(): List<CourseReminder> =
        courseReminderDao.getEnabled().map { it.toDomain() }

    override suspend fun getById(id: Long): CourseReminder? =
        courseReminderDao.getById(id)?.toDomain()

    override suspend fun getByCourseId(courseId: Long): CourseReminder? =
        courseReminderDao.getByCourseId(courseId)?.toDomain()

    override suspend fun save(reminder: CourseReminder): Long {
        val entity = reminder.toEntity()
        return if (reminder.id != 0L) {
            val existing = courseReminderDao.getById(reminder.id)
            if (existing != null) {
                courseReminderDao.update(entity)
                reminder.id
            } else {
                courseReminderDao.insert(entity.copy(id = 0))
            }
        } else {
            val existingByCourse = courseReminderDao.getByCourseId(reminder.courseId)
            if (existingByCourse != null) {
                courseReminderDao.update(entity.copy(id = existingByCourse.id))
                existingByCourse.id
            } else {
                courseReminderDao.insert(entity.copy(id = 0))
            }
        }
    }

    override suspend fun deleteById(id: Long) {
        courseReminderDao.deleteById(id)
    }

    override suspend fun deleteByCourseId(courseId: Long) {
        courseReminderDao.deleteByCourseId(courseId)
    }
}