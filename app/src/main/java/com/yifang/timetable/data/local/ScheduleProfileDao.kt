package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleProfileDao {
    @Query("SELECT * FROM schedule_profiles WHERE semesterId = :semesterId ORDER BY isActive DESC, id ASC")
    fun observeBySemester(semesterId: Long): Flow<List<ScheduleProfileEntity>>

    @Query("SELECT * FROM schedule_profiles WHERE semesterId = :semesterId AND isActive = 1 ORDER BY id ASC LIMIT 1")
    fun observeActive(semesterId: Long): Flow<ScheduleProfileEntity?>

    @Query("SELECT * FROM schedule_profiles WHERE id = :id")
    suspend fun getById(id: Long): ScheduleProfileEntity?

    @Query("SELECT * FROM schedule_profiles ORDER BY id ASC")
    suspend fun getAll(): List<ScheduleProfileEntity>

    @Query("SELECT COUNT(*) FROM schedule_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ScheduleProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<ScheduleProfileEntity>): List<Long>

    @Update
    suspend fun update(entity: ScheduleProfileEntity)

    @Query("UPDATE schedule_profiles SET isActive = 0 WHERE semesterId = :semesterId AND id != :keepId")
    suspend fun deactivateOthers(semesterId: Long, keepId: Long)

    @Query("DELETE FROM schedule_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}