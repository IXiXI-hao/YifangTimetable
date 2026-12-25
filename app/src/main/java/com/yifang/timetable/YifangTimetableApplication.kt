package com.yifang.timetable

import android.app.Application
import android.util.Log
import com.yifang.timetable.data.local.DatabaseSeeder
import com.yifang.timetable.data.payload.TodayCoursesMidnightScheduler
import com.yifang.timetable.data.payload.TodayCoursesPayloadCoordinator
import com.yifang.timetable.feature.reminder.scheduler.ReminderNotificationBuilder
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class YifangTimetableApplication : Application() {
    @Inject
    lateinit var databaseSeeder: DatabaseSeeder

    @Inject
    lateinit var notificationBuilder: ReminderNotificationBuilder

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var todayCoursesPayloadCoordinator: TodayCoursesPayloadCoordinator

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        notificationBuilder.createChannels()
        TodayCoursesMidnightScheduler.ensureScheduled(this)
        applicationScope.launch {
            databaseSeeder.seedIfNeeded()
            reminderScheduler.ensureFallbackWork()
            runCatching { reminderScheduler.rescheduleAll() }
                .onFailure { error -> Log.w(TAG, "Initial reminder scheduling failed", error) }
            todayCoursesPayloadCoordinator.start(applicationScope)
            Log.i(TAG, "Startup database initialization completed")
        }
    }

    private companion object {
        const val TAG = "YifangTimetableApp"
    }
}