package com.yifang.timetable.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class LaunchTab(val value: String) {
    TODAY("today"),
    SCHEDULE("schedule"),
    ;

    companion object {
        fun fromValue(value: String?): LaunchTab =
            entries.firstOrNull { it.value == value } ?: TODAY
    }
}

private const val LAUNCH_PREFS_NAME = "launch_prefs"
private const val LAUNCH_TAB_KEY = "launch_tab"

private val Context.launchPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = LAUNCH_PREFS_NAME,
)

@Singleton
class LaunchTabPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val launchTabKey = stringPreferencesKey(LAUNCH_TAB_KEY)

    val launchTab: kotlinx.coroutines.flow.Flow<LaunchTab> =
        context.launchPreferencesDataStore.data.map { preferences ->
            LaunchTab.fromValue(preferences[launchTabKey])
        }

    suspend fun getLaunchTab(): LaunchTab =
        LaunchTab.fromValue(context.launchPreferencesDataStore.data.first()[launchTabKey])

    suspend fun set(tab: LaunchTab) {
        context.launchPreferencesDataStore.edit { preferences ->
            preferences[launchTabKey] = tab.value
        }
    }
}
