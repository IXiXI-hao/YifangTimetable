package com.yifang.timetable.feature.today.model

import com.yifang.timetable.data.model.HomeworkNote

sealed interface TodayEvent {
    data class CourseClicked(val detail: CourseDetail) : TodayEvent

    data object DismissDetail : TodayEvent

    data object RefreshNow : TodayEvent

    data class NoteEntryClicked(val detail: CourseDetail) : TodayEvent

    data class NoteOpened(val note: HomeworkNote) : TodayEvent

    data object NoteEditorClosed : TodayEvent

    data object MessageConsumed : TodayEvent
}
