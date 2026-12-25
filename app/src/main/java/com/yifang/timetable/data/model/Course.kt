package com.yifang.timetable.data.model

data class Course(
    val id: Long = 0,
    val profileId: Long,
    val name: String,
    val teacher: String? = null,
    val location: String? = null,
    val colorHex: String,
    val isCustom: Boolean = false,
)