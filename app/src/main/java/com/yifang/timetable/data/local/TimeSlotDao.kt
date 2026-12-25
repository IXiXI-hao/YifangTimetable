package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeSlotDao {
    @Query("SELECT * FROM time_slots WHERE courseId = :courseId ORDER BY dayOfWeek ASC, startPeriod ASC")
    fun observeByCourse(courseId: Long): Flow<List<TimeSlotEntity>>

    @Query(
        """
        SELECT time_slots.* FROM time_slots
        INNER JOIN courses ON courses.id = time_slots.courseId
        WHERE courses.profileId = :profileId
        ORDER BY time_slots.dayOfWeek ASC, time_slots.startPeriod ASC
        """,
    )
    fun observeByProfile(profileId: Long): Flow<List<TimeSlotEntity>>

    @Query("SELECT * FROM time_slots WHERE id = :id")
    suspend fun getById(id: Long): TimeSlotEntity?

    @Query("SELECT * FROM time_slots WHERE courseId = :courseId ORDER BY dayOfWeek ASC, startPeriod ASC LIMIT 1")
    suspend fun getFirstByCourse(courseId: Long): TimeSlotEntity?

    @Query("SELECT * FROM time_slots ORDER BY id ASC")
    suspend fun getAll(): List<TimeSlotEntity>

    @Query("SELECT COUNT(*) FROM time_slots")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TimeSlotEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TimeSlotEntity>): List<Long>

    @Query("DELETE FROM time_slots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM time_slots WHERE courseId = :courseId")
    suspend fun deleteByCourseId(courseId: Long)
}