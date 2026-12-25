package com.yifang.timetable.data.payload

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * 跨天刷新任务：午夜后重算当日课程，并重写 DataStore 与 Wear OS Data Layer。
 */
class TodayCoursesMidnightWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val coordinator = EntryPointAccessors.fromApplication(
                applicationContext,
                TodayCoursesPayloadEntryPoint::class.java,
            ).todayCoursesPayloadCoordinator()
            coordinator.refreshNow()
            Log.i(TAG, "Midnight payload refresh completed")
            Result.success()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Log.w(TAG, "Midnight payload refresh failed", error)
            Result.retry()
        }
    }

    private companion object {
        const val TAG = "TodayCoursesMidnight"
    }
}

object TodayCoursesMidnightScheduler {
    const val UNIQUE_WORK_NAME = "yifang_today_courses_midnight"
    private const val WORK_TAG = "today_courses_midnight"
    private const val MIDNIGHT_BUFFER_MILLIS = 5_000L
    private const val TAG = "TodayCoursesMidnight"

    /**
     * 首次安排在下一个本地午夜后 5 秒，之后每 24 小时执行一次。
     * 使用 KEEP，避免 Worker 冷启动应用时被 Application.onCreate 重复调度替换。
     */
    fun ensureScheduled(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val delayMillis = millisUntilNextMidnight(nowMillis) + MIDNIGHT_BUFFER_MILLIS
        val request = PeriodicWorkRequestBuilder<TodayCoursesMidnightWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        )
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(WORK_TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        Log.i(TAG, "Midnight work ensured; initialDelayMillis=$delayMillis")
    }

    internal fun millisUntilNextMidnight(
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val nextMidnight = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (nextMidnight.timeInMillis - nowMillis).coerceAtLeast(0L)
    }
}