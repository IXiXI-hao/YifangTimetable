package com.yifang.timetable.feature.settings.model

import com.yifang.timetable.feature.settings.permission.PermissionSnapshot

enum class NotificationPrimaryAction {
    REQUEST_RUNTIME,
    OPEN_SETTINGS,
}

data class PermissionGuideUiState(
    val snapshot: PermissionSnapshot? = null,
    val notificationAction: NotificationPrimaryAction = NotificationPrimaryAction.OPEN_SETTINGS,
    val notificationRequestedThisSession: Boolean = false,
    val isTestingExactAlarm: Boolean = false,
    val message: String? = null,
) {
    val isLoading: Boolean get() = snapshot == null
}