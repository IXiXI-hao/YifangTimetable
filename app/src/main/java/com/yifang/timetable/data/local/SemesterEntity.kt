package com.yifang.timetable.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val startDateEpochDay: Long,
    val totalWeeks: Int,
    val isActive: Boolean,
    val manualCurrentWeek: Int? = null,
    val isArchived: Boolean = false,
    val archivedAtEpochDay: Long? = null,
)