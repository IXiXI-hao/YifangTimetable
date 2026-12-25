package com.yifang.timetable.data.model

data class TimeSlot(
    val id: Long = 0,
    val courseId: Long,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val startWeek: Int,
    val endWeek: Int,
    val weekType: WeekType = WeekType.ALL,
    val customWeeks: List<Int> = emptyList(),
)

enum class WeekType {
    ALL,
    ODD,
    EVEN,
    CUSTOM,
}