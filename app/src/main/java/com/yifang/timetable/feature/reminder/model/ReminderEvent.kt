package com.yifang.timetable.feature.reminder.model

sealed interface ReminderEvent {
    data object RefreshSystemState : ReminderEvent

    data class NotificationPermissionResult(val granted: Boolean) : ReminderEvent

    data object NewHomeworkClicked : ReminderEvent

    data class EditHomeworkClicked(val taskIds: List<Long>) : ReminderEvent

    data class HomeworkTitleChanged(val value: String) : ReminderEvent

    data class HomeworkWeekChanged(val value: String) : ReminderEvent

    data class HomeworkWeekdaySelected(val weekday: Int) : ReminderEvent

    data class HomeworkOffsetsChanged(val value: String) : ReminderEvent

    data class HomeworkTimeChanged(val value: String) : ReminderEvent

    data class HomeworkEnabledChanged(val enabled: Boolean) : ReminderEvent

    data class HomeworkCourseSelected(val courseId: Long?) : ReminderEvent

    data object SaveHomeworkClicked : ReminderEvent

    data object HomeworkDialogDismissed : ReminderEvent

    data class ToggleHomeworkGroup(val taskIds: List<Long>, val enabled: Boolean) : ReminderEvent

    data class DeleteHomeworkGroup(val taskIds: List<Long>) : ReminderEvent

    data class ToggleCourseReminder(val courseId: Long, val enabled: Boolean) : ReminderEvent

    data class CourseReminderEditClicked(val courseId: Long) : ReminderEvent

    data class CourseReminderOffsetChanged(val value: String) : ReminderEvent

    data class CourseReminderEnabledChanged(val enabled: Boolean) : ReminderEvent

    data object SaveCourseReminderClicked : ReminderEvent

    data object CourseReminderDialogDismissed : ReminderEvent

    data object TestReminderClicked : ReminderEvent

    data object MessageDismissed : ReminderEvent
}