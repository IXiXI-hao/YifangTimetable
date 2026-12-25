package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderTaskDao {
    @Query("SELECT * FROM reminder_tasks ORDER BY id DESC")
    fun observeAll(): Flow<List<ReminderTaskEntity>>

    @Query("SELECT * FROM reminder_tasks ORDER BY id ASC")
    suspend fun getAll(): List<ReminderTaskEntity>

    @Query("SELECT * FROM reminder_tasks WHERE enabled = 1 ORDER BY id ASC")
    suspend fun getEnabled(): List<ReminderTaskEntity>

    @Query("SELECT * FROM reminder_tasks WHERE id = :id")
    suspend fun getById(id: Long): ReminderTaskEntity?

    @Query("SELECT COUNT(*) FROM reminder_tasks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ReminderTaskEntity): Long

    @Update
    suspend fun update(entity: ReminderTaskEntity)

    @Query("DELETE FROM reminder_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminder_tasks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

@Dao
interface CourseReminderDao {
    @Query("SELECT * FROM course_reminders ORDER BY courseId ASC")
    fun observeAll(): Flow<List<CourseReminderEntity>>

    @Query("SELECT * FROM course_reminders ORDER BY courseId ASC")
    suspend fun getAll(): List<CourseReminderEntity>

    @Query("SELECT * FROM course_reminders WHERE enabled = 1 ORDER BY courseId ASC")
    suspend fun getEnabled(): List<CourseReminderEntity>

    @Query("SELECT * FROM course_reminders WHERE id = :id")
    suspend fun getById(id: Long): CourseReminderEntity?

    @Query("SELECT * FROM course_reminders WHERE courseId = :courseId LIMIT 1")
    suspend fun getByCourseId(courseId: Long): CourseReminderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CourseReminderEntity): Long

    @Update
    suspend fun update(entity: CourseReminderEntity)

    @Query("DELETE FROM course_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM course_reminders WHERE courseId = :courseId")
    suspend fun deleteByCourseId(courseId: Long)
}