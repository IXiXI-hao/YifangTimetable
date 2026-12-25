package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.SemesterDao
import com.yifang.timetable.data.model.Semester
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class OfflineSemesterRepository @Inject constructor(
    private val semesterDao: SemesterDao,
) : SemesterRepository {
    override fun observeAll(): Flow<List<Semester>> =
        semesterDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeActive(): Flow<Semester?> =
        semesterDao.observeActive().map { entity -> entity?.toDomain() }

    override suspend fun getById(id: Long): Semester? =
        semesterDao.getById(id)?.toDomain()

    override suspend fun save(semester: Semester): Long {
        val entity = semester.toEntity()
        val existing = if (semester.id != 0L) semesterDao.getById(semester.id) else null
        return if (existing != null) {
            // 使用 UPDATE 避免 REPLACE 删除父行导致作息方案、课程级联删除。
            semesterDao.update(entity)
            semester.id
        } else {
            semesterDao.insert(entity.copy(id = 0))
        }
    }

    override suspend fun deleteById(id: Long) {
        semesterDao.deleteById(id)
    }
}