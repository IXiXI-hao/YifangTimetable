package com.yifang.timetable.data.payload

import android.content.Context
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface WearDataLayerGateway {
    suspend fun connectedNodeIds(): List<String>

    suspend fun putDataItem(request: PutDataRequest)
}

@Singleton
class GoogleWearDataLayerGateway @Inject constructor(
    @ApplicationContext private val context: Context,
) : WearDataLayerGateway {
    override suspend fun connectedNodeIds(): List<String> = withContext(Dispatchers.IO) {
        Tasks.await(Wearable.getNodeClient(context).connectedNodes).map { node -> node.id }
    }

    override suspend fun putDataItem(request: PutDataRequest) {
        withContext(Dispatchers.IO) {
            Tasks.await(Wearable.getDataClient(context).putDataItem(request))
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PayloadModule {
    @Binds
    abstract fun bindWearDataLayerGateway(
        impl: GoogleWearDataLayerGateway,
    ): WearDataLayerGateway
}

enum class WearSyncStatus {
    PUSHED,
    PENDING_PUSH,
    SKIPPED_UNCHANGED,
}

data class WearSyncOutcome(
    val status: WearSyncStatus,
    val updatedAt: Long,
    val connectedNodeCount: Int,
    val pendingPush: Boolean,
)

/**
 * 将今日课程 JSON 写入 Wear OS Data Layer `/today_courses`。
 *
 * - DataMap 键：`json`（完整 JSON 字符串）、`updatedAt`（epoch millis）。
 * - 每次实际推送都调用 `setUrgent()`，让已连接手表尽快收到。
 * - 没有已连接节点或推送失败时记录待补推标记；下一次同步（仓库变更 / 应用启动 / 跨天 Worker）会重试最新内容。
 */
@Singleton
class TodayCoursesWearDataLayerSync @Inject constructor(
    private val gateway: WearDataLayerGateway,
    private val stateStore: WearSyncStateStore,
) {
    suspend fun sync(
        json: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): WearSyncOutcome {
        val state = stateStore.snapshot()
        if (!state.pendingPush && state.lastPushedJson == json) {
            return WearSyncOutcome(
                status = WearSyncStatus.SKIPPED_UNCHANGED,
                updatedAt = state.lastPushedAt,
                connectedNodeCount = 0,
                pendingPush = false,
            )
        }

        val reusePendingTimestamp = state.pendingPush &&
            state.pendingJson == json &&
            state.pendingUpdatedAt > 0L
        val updatedAt = if (reusePendingTimestamp) state.pendingUpdatedAt else nowMillis

        val connectedNodeIds = try {
            gateway.connectedNodeIds()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Log.w(TAG, "Unable to query Wear OS connected nodes; record pending push", error)
            stateStore.recordPending(json, updatedAt)
            return WearSyncOutcome(
                status = WearSyncStatus.PENDING_PUSH,
                updatedAt = updatedAt,
                connectedNodeCount = 0,
                pendingPush = true,
            )
        }

        if (connectedNodeIds.isEmpty()) {
            stateStore.recordPending(json, updatedAt)
            Log.i(TAG, "No Wear OS node connected; pending push recorded updatedAt=$updatedAt")
            return WearSyncOutcome(
                status = WearSyncStatus.PENDING_PUSH,
                updatedAt = updatedAt,
                connectedNodeCount = 0,
                pendingPush = true,
            )
        }

        return try {
            gateway.putDataItem(buildPutDataRequest(json, updatedAt))
            stateStore.recordPushed(json, updatedAt)
            Log.i(
                TAG,
                "Pushed $PATH urgent=true updatedAt=$updatedAt nodes=${connectedNodeIds.size}",
            )
            WearSyncOutcome(
                status = WearSyncStatus.PUSHED,
                updatedAt = updatedAt,
                connectedNodeCount = connectedNodeIds.size,
                pendingPush = false,
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            Log.w(TAG, "Wear OS push failed; pending push recorded", error)
            stateStore.recordPending(json, updatedAt)
            WearSyncOutcome(
                status = WearSyncStatus.PENDING_PUSH,
                updatedAt = updatedAt,
                connectedNodeCount = connectedNodeIds.size,
                pendingPush = true,
            )
        }
    }

    internal fun buildPutDataRequest(json: String, updatedAt: Long): PutDataRequest {
        val mapRequest = PutDataMapRequest.create(PATH)
        mapRequest.dataMap.putString(KEY_JSON, json)
        mapRequest.dataMap.putLong(KEY_UPDATED_AT, updatedAt)
        return mapRequest.asPutDataRequest().apply { setUrgent() }
    }

    companion object {
        const val PATH = "/today_courses"
        const val KEY_JSON = "json"
        const val KEY_UPDATED_AT = "updatedAt"
        private const val TAG = "TodayCoursesWear"
    }
}