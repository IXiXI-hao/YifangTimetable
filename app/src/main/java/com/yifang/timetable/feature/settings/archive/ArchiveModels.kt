package com.yifang.timetable.feature.settings.archive

import com.yifang.timetable.data.model.Semester

data class ArchiveSemesterSummary(
    val semester: Semester,
    val courseCount: Int,
    val eventCount: Int,
    val startDateText: String,
    val endDateText: String,
    val endEpochDay: Long,
)
