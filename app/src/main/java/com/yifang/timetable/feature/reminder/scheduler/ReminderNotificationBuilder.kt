package com.yifang.timetable.feature.reminder.scheduler

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yifang.timetable.MainActivity
import com.yifang.timetable.R
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.HomeworkNote
import com.yifang.timetable.data.model.ReminderTask
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderNotificationBuilder @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return
        val homeworkChannel = NotificationChannel(
            CHANNEL_HOMEWORK,
            "作业提醒",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "作业截止前与当天提醒"
        }
        val courseChannel = NotificationChannel(
            CHANNEL_COURSE,
            "课前提醒",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "按当前作息方案节次时间计算的课前提醒"
        }
        notificationManager.createNotificationChannel(homeworkChannel)
        notificationManager.createNotificationChannel(courseChannel)
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showHomeworkReminder(task: ReminderTask, course: Course?): Boolean {
        val courseSuffix = course?.let { "（《${it.name}》）" }.orEmpty()
        val text = "作业提醒：${task.title}$courseSuffix，记得按时完成"
        return postNotification(
            notificationId = NOTIFICATION_HOMEWORK_BASE + (task.id % NOTIFICATION_ID_RANGE).toInt(),
            channelId = CHANNEL_HOMEWORK,
            text = text,
        )
    }

    fun showHomeworkNoteReminder(note: HomeworkNote): Boolean {
        val summary = note.content
            ?.trim()
            ?.replace(Regex("\\s+"), " ")
            ?.take(40)
            .orEmpty()
        val hasImages = note.imageList().isNotEmpty()
        val text = when {
            summary.isNotBlank() && hasImages ->
                "作业提醒：《${note.courseName}》$summary（有作业照片，记得查看）"
            summary.isNotBlank() ->
                "作业提醒：《${note.courseName}》$summary"
            else ->
                "作业提醒：《${note.courseName}》有作业照片，记得查看"
        }
        return postNotification(
            notificationId = NOTIFICATION_NOTE_BASE + (note.id % NOTIFICATION_ID_RANGE).toInt(),
            channelId = CHANNEL_HOMEWORK,
            text = text,
        )
    }

    fun showCourseReminder(course: Course): Boolean {
        val location = course.location?.takeIf { it.isNotBlank() } ?: "教室待定"
        val text = "一方课表提醒：下一节《${course.name}》在 $location，记得带好课本"
        return postNotification(
            notificationId = NOTIFICATION_COURSE_BASE + (course.id % NOTIFICATION_ID_RANGE).toInt(),
            channelId = CHANNEL_COURSE,
            text = text,
        )
    }

    fun showTestReminder(): Boolean = postNotification(
        notificationId = NOTIFICATION_TEST_ID,
        channelId = CHANNEL_HOMEWORK,
        text = "测试通知：消息推送正常，点按可返回一方课表",
    )

    fun showTestAlarmReminder(): Boolean = postNotification(
        notificationId = NOTIFICATION_TEST_ALARM_ID,
        channelId = CHANNEL_HOMEWORK,
        text = "测试精确闹钟：准点提醒已触发，闹钟链路正常，点按可返回一方课表",
    )

    private fun postNotification(
        notificationId: Int,
        channelId: String,
        text: String,
    ): Boolean {
        if (!hasNotificationPermission()) return false
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(APP_DISPLAY_NAME)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(mainActivityPendingIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun mainActivityPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_CONTENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_HOMEWORK = "homework_reminders"
        const val CHANNEL_COURSE = "course_reminders"
        const val APP_DISPLAY_NAME = "一方课表"
        private const val NOTIFICATION_HOMEWORK_BASE = 100_000
        private const val NOTIFICATION_COURSE_BASE = 200_000
        private const val NOTIFICATION_NOTE_BASE = 400_000
        private const val NOTIFICATION_TEST_ID = 300_001
        private const val NOTIFICATION_TEST_ALARM_ID = 300_002
        private const val NOTIFICATION_ID_RANGE = 100_000L
        private const val REQUEST_CODE_CONTENT = 0
    }
}