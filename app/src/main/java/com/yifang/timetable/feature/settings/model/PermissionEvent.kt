package com.yifang.timetable.feature.settings.model

sealed interface PermissionEvent {
    data object RefreshRequested : PermissionEvent

    data object NotificationRuntimeRequestStarted : PermissionEvent

    data class NotificationPermissionResult(val granted: Boolean) : PermissionEvent

    data object NotificationSettingsClicked : PermissionEvent

    data object ExactAlarmSettingsClicked : PermissionEvent

    data object BatteryOptimizationSettingsClicked : PermissionEvent

    data object AutoStartSettingsClicked : PermissionEvent

    data object AppDetailsClicked : PermissionEvent

    data object TestNotificationClicked : PermissionEvent

    data object TestExactAlarmClicked : PermissionEvent

    data object MessageDismissed : PermissionEvent
}