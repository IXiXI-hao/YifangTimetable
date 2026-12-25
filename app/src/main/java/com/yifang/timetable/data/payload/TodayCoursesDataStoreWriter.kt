package com.yifang.timetable.data.payload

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

private const val TODAY_COURSES_DATASTORE_NAME = "yifang_today_courses"
private const val TODAY_COURSES_JSON_KEY = "today_courses_json"

private val Context.todayCoursesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = TODAY_COURSES_DATASTORE_NAME,
)

@Singleton
class TodayCoursesDataStoreWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val todayCoursesJsonKey = stringPreferencesKey(TODAY_COURSES_JSON_KEY)

    /**
     * 返回是否实际发生变更；内容一致时跳过写入，避免无意义的磁盘写入。
     */
    suspend fun writeJson(json: String): Boolean {
        val current = context.todayCoursesDataStore.data.first()[todayCoursesJsonKey]
        if (current == json) return false
        context.todayCoursesDataStore.edit { preferences ->
            preferences[todayCoursesJsonKey] = json
        }
        return true
    }

    suspend fun readJson(): String? =
        context.todayCoursesDataStore.data.first()[todayCoursesJsonKey]
}