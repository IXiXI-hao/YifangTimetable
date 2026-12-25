package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.Semester
import kotlinx.coroutines.flow.Flow

interface SemesterRepository {
    fun observeAll(): Flow<List<Semester>>

    fun observeActive(): Flow<Semester?>

    suspend fun getById(id: Long): Semester?

    suspend fun save(semester: Semester): Long

    suspend fun deleteById(id: Long)
}