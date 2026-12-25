package com.yifang.timetable.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    data object Today : Screen(
        route = "today",
        label = "今日",
        icon = Icons.Default.Home,
    )

    data object Schedule : Screen(
        route = "schedule",
        label = "课表",
        icon = Icons.Default.DateRange,
    )

    data object Reminder : Screen(
        route = "reminder",
        label = "提醒",
        icon = Icons.Default.Notifications,
    )

    data object Settings : Screen(
        route = "settings",
        label = "设置",
        icon = Icons.Default.Settings,
    )

    companion object {
        const val ScheduleImportRoute: String = "schedule/import"
        const val SettingsPermissionRoute: String = "settings/permissions"
        const val SettingsBackupRoute: String = "settings/backup"
        const val SettingsAboutRoute: String = "settings/about"
        const val SettingsLimitationsRoute: String = "settings/about/limitations"
        const val SettingsArchiveRoute: String = "settings/archive"
        const val SettingsArchiveDetailRoute: String = "settings/archive/{semesterId}"
        const val SettingsNewSemesterRoute: String = "settings/new-semester"

        const val SettingsArchiveDetailRoutePrefix: String = "settings/archive/"

        fun settingsArchiveDetailRoute(semesterId: Long): String =
            "$SettingsArchiveDetailRoutePrefix$semesterId"

        val bottomTabs: List<Screen> = listOf(
            Today,
            Schedule,
            Reminder,
            Settings,
        )
    }
}