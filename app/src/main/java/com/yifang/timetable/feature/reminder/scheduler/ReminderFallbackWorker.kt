package com.yifang.timetable.feature.reminder.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import java.util.concurrent.TimeUnit

class ReminderFallbackWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val scheduler = EntryPointAccessors.fromApplication(
                applicationContext,
                ReminderEntryPoint::class.java,
            ).reminderScheduler()
            scheduler.performFallbackCheck()
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "yifang_reminder_fallback"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderFallbackWorker>(
                15,
                TimeUnit.MINUTES,
                5,
                TimeUnit.MINUTES,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}