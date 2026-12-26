package com.yifang.timetable.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeworkNoteDao {
    @Query("SELECT * FROM homework_notes WHERE noteDateEpochDay = :epochDay ORDER BY createdAtMillis DESC, id DESC")
    fun observeByDate(epochDay: Long): Flow<List<HomeworkNoteEntity>>

    @Query("SELECT * FROM homework_notes ORDER BY id ASC")
    suspend fun getAll(): List<HomeworkNoteEntity>

    @Query("SELECT * FROM homework_notes WHERE id = :id")
    suspend fun getById(id: Long): HomeworkNoteEntity?

    @Query(
        """
        SELECT * FROM homework_notes
        WHERE remindAtEpochMillis IS NOT NULL
          AND remindAtEpochMillis > :afterMillis
          AND remindAtEpochMillis <= :untilMillis
        ORDER BY remindAtEpochMillis ASC, id ASC
        """,
    )
    suspend fun getScheduled(afterMillis: Long, untilMillis: Long): List<HomeworkNoteEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: HomeworkNoteEntity): Long

    @Update
    suspend fun update(entity: HomeworkNoteEntity)

    @Query("DELETE FROM homework_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM homework_notes")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<HomeworkNoteEntity>): List<Long>
}
