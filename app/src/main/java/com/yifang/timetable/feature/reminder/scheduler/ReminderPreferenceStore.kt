package com.yifang.timetable.feature.reminder.scheduler

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderPreferenceStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getScheduledRequestCodes(): Set<Int> =
        prefs.getStringSet(KEY_SCHEDULED_CODES, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()

    fun addScheduledRequestCode(code: Int) {
        val updated = getScheduledRequestCodes() + code
        prefs.edit().putStringSet(KEY_SCHEDULED_CODES, updated.map(Int::toString).toSet()).apply()
    }

    fun removeScheduledRequestCode(code: Int) {
        val updated = getScheduledRequestCodes() - code
        prefs.edit().putStringSet(KEY_SCHEDULED_CODES, updated.map(Int::toString).toSet()).apply()
    }

    fun clearScheduledRequestCodes() {
        prefs.edit().remove(KEY_SCHEDULED_CODES).apply()
    }

    fun wasDelivered(deliveryKey: String): Boolean = prefs.contains(deliveryKey)

    fun markDelivered(deliveryKey: String, deliveredAtMillis: Long) {
        prefs.edit().putLong(deliveryKey, deliveredAtMillis).apply()
    }

    fun pruneDelivered(nowMillis: Long) {
        val cutoff = nowMillis - DELIVERED_RETENTION_MILLIS
        val editor = prefs.edit()
        var changed = false
        prefs.all.forEach { (key, value) ->
            if (key != KEY_SCHEDULED_CODES && value is Long && value < cutoff) {
                editor.remove(key)
                changed = true
            }
        }
        if (changed) editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "reminder_scheduler_prefs"
        private const val KEY_SCHEDULED_CODES = "scheduled_request_codes"
        private const val DELIVERED_RETENTION_MILLIS = 7L * 24 * 60 * 60 * 1000
    }
}