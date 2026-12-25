package com.yifang.timetable.feature.today.model

sealed interface TodayEvent {
    data class CourseClicked(val detail: CourseDetail) : TodayEvent

    data object DismissDetail : TodayEvent

    data object RefreshNow : TodayEvent
}
