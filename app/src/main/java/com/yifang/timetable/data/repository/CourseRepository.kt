package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.Course
import kotlinx.coroutines.flow.Flow

interface CourseRepository {
    fun observeByProfile(profileId: Long): Flow<List<Course>>

    suspend fun getById(id: Long): Course?

    suspend fun countBySemester(semesterId: Long, isCustom: Boolean): Int

    suspend fun save(course: Course): Long

    suspend fun deleteById(id: Long)
}