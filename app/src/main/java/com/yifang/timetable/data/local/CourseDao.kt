package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses WHERE profileId = :profileId ORDER BY id ASC")
    fun observeByProfile(profileId: Long): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :id")
    suspend fun getById(id: Long): CourseEntity?

    @Query("SELECT * FROM courses ORDER BY id ASC")
    suspend fun getAll(): List<CourseEntity>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun count(): Int

    @Query(
        """
        SELECT COUNT(*) FROM courses c
        INNER JOIN schedule_profiles p ON c.profileId = p.id
        WHERE p.semesterId = :semesterId AND c.isCustom = :isCustom
        """,
    )
    suspend fun countBySemester(semesterId: Long, isCustom: Boolean): Int

    @Query(
        """
        SELECT courses.* FROM courses
        INNER JOIN time_slots ON time_slots.courseId = courses.id
        WHERE courses.profileId = :profileId
          AND LOWER(TRIM(courses.name)) = :normalizedName
          AND time_slots.dayOfWeek = :dayOfWeek
          AND time_slots.startPeriod = :startPeriod
          AND time_slots.endPeriod = :endPeriod
          AND time_slots.weekType = :weekType
          AND time_slots.startWeek = :startWeek
          AND time_slots.endWeek = :endWeek
          AND time_slots.customWeeks = :customWeeks
          AND courses.isCustom = :isCustom
        ORDER BY courses.id ASC
        LIMIT 1
        """,
    )
    suspend fun findDuplicate(
        profileId: Long,
        normalizedName: String,
        dayOfWeek: Int,
        startPeriod: Int,
        endPeriod: Int,
        weekType: String,
        startWeek: Int,
        endWeek: Int,
        customWeeks: String,
        isCustom: Boolean,
    ): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CourseEntity): Long

    @Update
    suspend fun update(entity: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CourseEntity>): List<Long>

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteById(id: Long)
}