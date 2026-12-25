package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.ReminderTaskDao
import com.yifang.timetable.data.model.ReminderTask
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ReminderTaskRepository {
    fun observeAll(): Flow<List<ReminderTask>>

    suspend fun getAll(): List<ReminderTask>

    suspend fun getEnabled(): List<ReminderTask>

    suspend fun getById(id: Long): ReminderTask?

    suspend fun save(task: ReminderTask): Long

    suspend fun deleteById(id: Long)

    suspend fun deleteByIds(ids: List<Long>)
}

@Singleton
class OfflineReminderTaskRepository @Inject constructor(
    private val reminderTaskDao: ReminderTaskDao,
) : ReminderTaskRepository {
    override fun observeAll(): Flow<List<ReminderTask>> =
        reminderTaskDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAll(): List<ReminderTask> =
        reminderTaskDao.getAll().map { it.toDomain() }

    override suspend fun getEnabled(): List<ReminderTask> =
        reminderTaskDao.getEnabled().map { it.toDomain() }

    override suspend fun getById(id: Long): ReminderTask? =
        reminderTaskDao.getById(id)?.toDomain()

    override suspend fun save(task: ReminderTask): Long {
        val entity = task.toEntity()
        return if (task.id != 0L) {
            val existing = reminderTaskDao.getById(task.id)
            if (existing != null) {
                reminderTaskDao.update(entity)
                task.id
            } else {
                reminderTaskDao.insert(entity.copy(id = 0))
            }
        } else {
            reminderTaskDao.insert(entity.copy(id = 0))
        }
    }

    override suspend fun deleteById(id: Long) {
        reminderTaskDao.deleteById(id)
    }

    override suspend fun deleteByIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        reminderTaskDao.deleteByIds(ids)
    }
}