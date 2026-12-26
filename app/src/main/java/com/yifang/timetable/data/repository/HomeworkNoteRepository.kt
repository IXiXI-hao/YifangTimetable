package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.HomeworkNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface HomeworkNoteRepository {
    fun observeByDate(epochDay: Long): Flow<List<HomeworkNote>>

    suspend fun getAll(): List<HomeworkNote>

    suspend fun getById(id: Long): HomeworkNote?

    suspend fun getScheduled(afterMillis: Long, untilMillis: Long): List<HomeworkNote>

    suspend fun save(note: HomeworkNote): Long

    suspend fun deleteById(id: Long)

    suspend fun replaceAll(notes: List<HomeworkNote>)
}

@Singleton
class OfflineHomeworkNoteRepository @Inject constructor(
    private val homeworkNoteDao: com.yifang.timetable.data.local.HomeworkNoteDao,
) : HomeworkNoteRepository {
    override fun observeByDate(epochDay: Long): Flow<List<HomeworkNote>> =
        homeworkNoteDao.observeByDate(epochDay).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAll(): List<HomeworkNote> =
        homeworkNoteDao.getAll().map { it.toDomain() }

    override suspend fun getById(id: Long): HomeworkNote? =
        homeworkNoteDao.getById(id)?.toDomain()

    override suspend fun getScheduled(afterMillis: Long, untilMillis: Long): List<HomeworkNote> =
        homeworkNoteDao.getScheduled(afterMillis, untilMillis).map { it.toDomain() }

    override suspend fun save(note: HomeworkNote): Long {
        val entity = note.toEntity()
        return if (note.id != 0L) {
            val existing = homeworkNoteDao.getById(note.id)
            if (existing != null) {
                homeworkNoteDao.update(entity)
                note.id
            } else {
                homeworkNoteDao.insert(entity.copy(id = 0))
            }
        } else {
            homeworkNoteDao.insert(entity.copy(id = 0))
        }
    }

    override suspend fun deleteById(id: Long) {
        homeworkNoteDao.deleteById(id)
    }

    override suspend fun replaceAll(notes: List<HomeworkNote>) {
        homeworkNoteDao.deleteAll()
        if (notes.isNotEmpty()) {
            homeworkNoteDao.insertAll(notes.map { it.toEntity().copy(id = 0) })
        }
    }
}
