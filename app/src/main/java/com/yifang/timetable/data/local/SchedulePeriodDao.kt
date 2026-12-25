package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SchedulePeriodDao {
    @Query("SELECT * FROM schedule_periods WHERE profileId = :profileId")
    fun observeByProfile(profileId: Long): Flow<List<SchedulePeriodEntity>>

    @Query("SELECT * FROM schedule_periods")
    fun observeAll(): Flow<List<SchedulePeriodEntity>>

    @Query("SELECT * FROM schedule_periods WHERE profileId = :profileId")
    suspend fun getByProfile(profileId: Long): List<SchedulePeriodEntity>

    @Query("SELECT * FROM schedule_periods ORDER BY id ASC")
    suspend fun getAll(): List<SchedulePeriodEntity>

    @Query("SELECT COUNT(*) FROM schedule_periods")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<SchedulePeriodEntity>): List<Long>

    @Query("DELETE FROM schedule_periods WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: Long)
}