package com.yifang.timetable.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yifang.timetable.data.preferences.LaunchTab
import com.yifang.timetable.data.preferences.LaunchTabPreferences
import com.yifang.timetable.feature.imports.ImportScreen
import com.yifang.timetable.feature.reminder.ReminderScreen
import com.yifang.timetable.feature.schedule.ScheduleScreen
import com.yifang.timetable.feature.settings.AboutScreen
import com.yifang.timetable.feature.settings.KnownLimitationsScreen
import com.yifang.timetable.feature.settings.PermissionGuideScreen
import com.yifang.timetable.feature.settings.SettingsScreen
import com.yifang.timetable.feature.settings.archive.ArchiveSemesterDetailScreen
import com.yifang.timetable.feature.settings.archive.ArchiveSemestersScreen
import com.yifang.timetable.feature.settings.export.BackupScreen
import com.yifang.timetable.feature.settings.semester.NewSemesterScreen
import com.yifang.timetable.feature.today.TodayScreen

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val launchTabPreferences = remember { LaunchTabPreferences(context.applicationContext) }
    val launchTab by produceState<LaunchTab?>(initialValue = null) {
        launchTabPreferences.launchTab.collect { value = it }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val navigateToTab: (Screen) -> Unit = { screen ->
        navController.navigate(screen.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                Screen.bottomTabs.forEach { screen ->
                    val selected = when (screen) {
                        Screen.Schedule -> currentRoute == Screen.Schedule.route ||
                            currentRoute?.startsWith("${Screen.Schedule.route}/") == true

                        Screen.Settings -> currentRoute == Screen.Settings.route ||
                            currentRoute?.startsWith("${Screen.Settings.route}/") == true

                        else -> currentRoute == screen.route
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateToTab(screen) },
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.label,
                            )
                        },
                        label = { Text(text = screen.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        if (launchTab == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            return@Scaffold
        }

        val startDestination = when (launchTab) {
            LaunchTab.SCHEDULE -> Screen.Schedule.route
            LaunchTab.TODAY, null -> Screen.Today.route
        }

        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Today.route) { TodayScreen() }
            composable(Screen.Schedule.route) {
                ScheduleScreen(
                    onImportClick = {
                        navController.navigate(Screen.ScheduleImportRoute)
                    },
                    onNewSemesterClick = {
                        navController.navigate(Screen.SettingsNewSemesterRoute)
                    },
                    onOpenArchiveClick = {
                        navController.navigate(Screen.SettingsArchiveRoute)
                    },
                )
            }
            composable(Screen.ScheduleImportRoute) {
                ImportScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Screen.Reminder.route) {
                ReminderScreen(
                    onOpenPermissionGuide = {
                        navController.navigate(Screen.SettingsPermissionRoute)
                    },
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onOpenPermissionGuide = {
                        navController.navigate(Screen.SettingsPermissionRoute)
                    },
                    onOpenReminder = { navigateToTab(Screen.Reminder) },
                    onOpenBackup = { navController.navigate(Screen.SettingsBackupRoute) },
                    onOpenAbout = { navController.navigate(Screen.SettingsAboutRoute) },
                    onOpenArchive = { navController.navigate(Screen.SettingsArchiveRoute) },
                )
            }
            composable(Screen.SettingsArchiveRoute) {
                ArchiveSemestersScreen(
                    onBack = { navController.popBackStack() },
                    onOpenNewSemester = { navController.navigate(Screen.SettingsNewSemesterRoute) },
                    onOpenDetail = { id ->
                        navController.navigate(Screen.settingsArchiveDetailRoute(id))
                    },
                )
            }
            composable(Screen.SettingsArchiveDetailRoute) {
                ArchiveSemesterDetailScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Screen.SettingsNewSemesterRoute) {
                NewSemesterScreen(
                    onCancel = { navController.popBackStack() },
                    onCreated = {
                        navController.popBackStack()
                        navigateToTab(Screen.Schedule)
                    },
                )
            }
            composable(Screen.SettingsPermissionRoute) {
                PermissionGuideScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Screen.SettingsBackupRoute) {
                BackupScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Screen.SettingsAboutRoute) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLimitations = { navController.navigate(Screen.SettingsLimitationsRoute) },
                )
            }
            composable(Screen.SettingsLimitationsRoute) {
                KnownLimitationsScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
