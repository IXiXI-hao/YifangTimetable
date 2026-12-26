package com.yifang.timetable.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "homework_notes",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["courseId"])],
)
data class HomeworkNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val courseId: Long?,
    val courseName: String,
    val noteDateEpochDay: Long,
    val content: String?,
    val imagePaths: String?,
    val remindAtEpochMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)
