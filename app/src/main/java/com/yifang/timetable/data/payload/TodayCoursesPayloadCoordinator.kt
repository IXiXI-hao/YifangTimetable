package com.yifang.timetable.data.payload

import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TodayCoursesPayloadEntryPoint {
    fun todayCoursesPayloadCoordinator(): TodayCoursesPayloadCoordinator
}

/**
 * 把 Provider 产出的今日课程同步到 DataStore 和 Wear OS Data Layer。
 * 仓库变更与跨天由 Provider Flow 驱动；WorkManager 冷启动时调用 [refreshNow] 一次性重算。
 */
@Singleton
class TodayCoursesPayloadCoordinator @Inject constructor(
    private val provider: TodayCoursesPayloadProvider,
    private val dataStoreWriter: TodayCoursesDataStoreWriter,
    private val wearDataLayerSync: TodayCoursesWearDataLayerSync,
) {
    private val started = AtomicBoolean(false)
    private val syncMutex = Mutex()

    fun start(scope: CoroutineScope) {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            provider.observeTodayCourses()
                .catch { error ->
                    Log.e(TAG, "Observing today payload failed", error)
                }
                .collect { payload ->
                    try {
                        syncPayload(payload)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Throwable) {
                        Log.w(TAG, "Reactive payload sync failed", error)
                    }
                }
        }
    }

    suspend fun refreshNow(nowMillis: Long = System.currentTimeMillis()) {
        val payload = provider.buildTodayCourses(nowMillis)
        syncPayload(payload)
    }

    private suspend fun syncPayload(payload: TodayCoursesPayload) {
        val json = TodayCoursesJsonCodec.encode(payload)
        syncMutex.withLock {
            val dataStoreChanged = dataStoreWriter.writeJson(json)
            val wearOutcome = wearDataLayerSync.sync(json, System.currentTimeMillis())
            Log.i(
                TAG,
                "Synced date=${payload.date} weekday=${payload.weekday} " +
                    "currentWeek=${payload.currentWeek} courses=${payload.courses.size} " +
                    "dataStoreChanged=$dataStoreChanged wearStatus=${wearOutcome.status} " +
                    "pendingPush=${wearOutcome.pendingPush} json=$json",
            )
        }
    }

    private companion object {
        const val TAG = "TodayCoursesPayload"
    }
}