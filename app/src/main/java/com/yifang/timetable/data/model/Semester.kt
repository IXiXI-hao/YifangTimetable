package com.yifang.timetable.data.model

data class Semester(
    val id: Long = 0,
    val name: String,
    val startDateEpochDay: Long,
    val totalWeeks: Int,
    val isActive: Boolean,
    val manualCurrentWeek: Int? = null,
    val isArchived: Boolean = false,
    val archivedAtEpochDay: Long? = null,
)