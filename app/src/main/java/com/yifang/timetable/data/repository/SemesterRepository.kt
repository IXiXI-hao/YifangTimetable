package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.Semester
import kotlinx.coroutines.flow.Flow

interface SemesterRepository {
    fun observeAll(): Flow<List<Semester>>

    fun observeActive(): Flow<Semester?>

    fun observeById(id: Long): Flow<Semester?>

    fun observeArchived(): Flow<List<Semester>>

    suspend fun getActiveOnce(): Semester?

    suspend fun getById(id: Long): Semester?

    suspend fun save(semester: Semester): Long

    suspend fun archive(id: Long, archivedAtEpochDay: Long)

    suspend fun createNewSemester(
        name: String,
        startDateEpochDay: Long,
        totalWeeks: Int,
        todayEpochDay: Long,
    ): Long

    suspend fun deleteById(id: Long)
}