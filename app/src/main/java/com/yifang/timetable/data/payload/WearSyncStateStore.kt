package com.yifang.timetable.data.payload

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private const val WEAR_SYNC_DATASTORE_NAME = "yifang_wear_sync"

private val Context.wearSyncDataStore: DataStore<Preferences> by preferencesDataStore(
    name = WEAR_SYNC_DATASTORE_NAME,
)

data class WearSyncState(
    val pendingPush: Boolean,
    val pendingJson: String?,
    val pendingUpdatedAt: Long,
    val lastPushedJson: String?,
    val lastPushedAt: Long,
)

/**
 * 记录 Wear OS Data Layer 同步状态：手表未连接时保存待补推标记与最近一次待推送内容。
 */
@Singleton
class WearSyncStateStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val pendingPushKey = booleanPreferencesKey("wear_pending_push")
    private val pendingJsonKey = stringPreferencesKey("wear_pending_json")
    private val pendingUpdatedAtKey = longPreferencesKey("wear_pending_updated_at")
    private val lastPushedJsonKey = stringPreferencesKey("wear_last_pushed_json")
    private val lastPushedAtKey = longPreferencesKey("wear_last_pushed_at")

    suspend fun snapshot(): WearSyncState {
        val preferences = context.wearSyncDataStore.data.first()
        val pendingPush = preferences[pendingPushKey] ?: false
        return WearSyncState(
            pendingPush = pendingPush,
            pendingJson = if (pendingPush) preferences[pendingJsonKey] else null,
            pendingUpdatedAt = if (pendingPush) preferences[pendingUpdatedAtKey] ?: 0L else 0L,
            lastPushedJson = preferences[lastPushedJsonKey],
            lastPushedAt = preferences[lastPushedAtKey] ?: 0L,
        )
    }

    suspend fun recordPending(json: String, updatedAt: Long) {
        context.wearSyncDataStore.edit { preferences ->
            preferences[pendingPushKey] = true
            preferences[pendingJsonKey] = json
            preferences[pendingUpdatedAtKey] = updatedAt
        }
    }

    suspend fun recordPushed(json: String, updatedAt: Long) {
        context.wearSyncDataStore.edit { preferences ->
            preferences[pendingPushKey] = false
            preferences.remove(pendingJsonKey)
            preferences.remove(pendingUpdatedAtKey)
            preferences[lastPushedJsonKey] = json
            preferences[lastPushedAtKey] = updatedAt
        }
    }
}