package com.yifang.timetable.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yifang.timetable.feature.imports.ImportScreen
import com.yifang.timetable.feature.reminder.ReminderScreen
import com.yifang.timetable.feature.schedule.ScheduleScreen
import com.yifang.timetable.feature.settings.AboutScreen
import com.yifang.timetable.feature.settings.KnownLimitationsScreen
import com.yifang.timetable.feature.settings.PermissionGuideScreen
import com.yifang.timetable.feature.settings.SettingsScreen
import com.yifang.timetable.feature.settings.export.BackupScreen
import com.yifang.timetable.feature.today.TodayScreen

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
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
        NavHost(
            navController = navController,
            startDestination = Screen.Today.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Screen.Today.route) { TodayScreen() }
            composable(Screen.Schedule.route) {
                ScheduleScreen(
                    onImportClick = {
                        navController.navigate(Screen.ScheduleImportRoute)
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