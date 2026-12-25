package com.yifang.timetable.feature.reminder.model

data class HomeworkTriggerUi(
    val taskId: Long,
    val offsetDays: Int,
    val offsetLabel: String,
    val triggerDateTimeText: String,
    val statusText: String,
    val isExpired: Boolean,
)

data class HomeworkTaskGroupUi(
    val key: String,
    val title: String,
    val targetWeek: Int,
    val targetWeekday: Int,
    val remindTime: String,
    val enabled: Boolean,
    val courseId: Long?,
    val courseName: String?,
    val taskIds: List<Long>,
    val triggers: List<HomeworkTriggerUi>,
)

data class CourseReminderUi(
    val courseId: Long,
    val courseName: String,
    val teacher: String?,
    val location: String?,
    val colorHex: String,
    val hasReminder: Boolean,
    val enabled: Boolean,
    val offsetMinutes: Int,
    val nextTriggerText: String,
)

data class CourseOption(
    val id: Long,
    val name: String,
)

data class HomeworkTaskDraft(
    val editingTaskIds: List<Long> = emptyList(),
    val title: String = "",
    val targetWeek: String = "1",
    val targetWeekday: Int = 1,
    val offsetsText: String = "0",
    val remindTime: String = "20:00",
    val enabled: Boolean = true,
    val courseId: Long? = null,
    val error: String? = null,
) {
    val isEditing: Boolean get() = editingTaskIds.isNotEmpty()
}

data class CourseReminderDialogState(
    val courseId: Long,
    val courseName: String,
    val offsetText: String = "15",
    val enabled: Boolean = true,
    val error: String? = null,
)

data class ReminderUiState(
    val isLoading: Boolean = true,
    val todayText: String = "",
    val semesterSummaryText: String = "",
    val schedulerModeText: String = "",
    val exactAlarmAllowed: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val homeworkGroups: List<HomeworkTaskGroupUi> = emptyList(),
    val courseReminders: List<CourseReminderUi> = emptyList(),
    val availableCourses: List<CourseOption> = emptyList(),
    val totalHomeworkRules: Int = 0,
    val message: String? = null,
    val isSaving: Boolean = false,
    val homeworkDialog: HomeworkTaskDraft? = null,
    val courseReminderDialog: CourseReminderDialogState? = null,
)

internal data class ReminderTransientState(
    val exactAlarmAllowed: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val homeworkDialog: HomeworkTaskDraft? = null,
    val courseReminderDialog: CourseReminderDialogState? = null,
    val message: String? = null,
    val isSaving: Boolean = false,
)