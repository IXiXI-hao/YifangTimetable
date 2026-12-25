package com.yifang.timetable.feature.today.model

sealed interface TodayEvent {
    data class SelectTab(val tab: TodayTab) : TodayEvent

    data object PreviousWeek : TodayEvent

    data object NextWeek : TodayEvent

    data object BackToCurrentWeek : TodayEvent

    data class CourseClicked(val detail: CourseDetail) : TodayEvent

    data object DismissDetail : TodayEvent

    data object RefreshNow : TodayEvent
}