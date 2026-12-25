package com.yifang.timetable.feature.reminder.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val kind = intent.getStringExtra(EXTRA_KIND)
            ?.let { value -> runCatching { ReminderKind.valueOf(value) }.getOrNull() }
            ?: return
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, 0L)
        val triggerAtMillis = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
        val dispatch = ReminderDispatch(
            kind = kind,
            reminderId = reminderId,
            triggerAtMillis = triggerAtMillis,
        )
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val scheduler = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    ReminderEntryPoint::class.java,
                ).reminderScheduler()
                scheduler.handleReminder(dispatch)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.yifang.timetable.action.REMINDER"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TRIGGER_AT = "extra_trigger_at"
    }
}