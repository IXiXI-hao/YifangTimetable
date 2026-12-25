package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SemesterDao {
    @Query("SELECT * FROM semesters ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters WHERE isActive = 1 ORDER BY id ASC LIMIT 1")
    fun observeActive(): Flow<SemesterEntity?>

    @Query("SELECT * FROM semesters WHERE isArchived = 1 ORDER BY startDateEpochDay DESC, id DESC")
    fun observeArchived(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters WHERE id = :id")
    fun observeById(id: Long): Flow<SemesterEntity?>

    @Query("SELECT * FROM semesters WHERE id = :id")
    suspend fun getById(id: Long): SemesterEntity?

    @Query("SELECT * FROM semesters WHERE isActive = 1 ORDER BY id ASC LIMIT 1")
    suspend fun getActiveOnce(): SemesterEntity?

    @Query("SELECT * FROM semesters ORDER BY id ASC")
    suspend fun getAll(): List<SemesterEntity>

    @Query("SELECT COUNT(*) FROM semesters")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: SemesterEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<SemesterEntity>): List<Long>

    @Update
    suspend fun update(entity: SemesterEntity)

    @Query("UPDATE semesters SET isActive = 0")
    suspend fun clearActive()

    @Query(
        """
        UPDATE semesters
        SET isArchived = 1, archivedAtEpochDay = :archivedAtEpochDay
        WHERE id = :id AND isArchived = 0
        """,
    )
    suspend fun archive(id: Long, archivedAtEpochDay: Long)

    @Query("DELETE FROM semesters WHERE id = :id")
    suspend fun deleteById(id: Long)
}