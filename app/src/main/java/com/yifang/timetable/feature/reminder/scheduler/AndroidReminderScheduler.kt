package com.yifang.timetable.feature.reminder.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.CourseReminder
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.ReminderTask
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.repository.CourseReminderRepository
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.HomeworkNoteRepository
import com.yifang.timetable.data.repository.ReminderTaskRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class AndroidReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reminderTaskRepository: ReminderTaskRepository,
    private val courseReminderRepository: CourseReminderRepository,
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
    private val homeworkNoteRepository: HomeworkNoteRepository,
    private val notificationBuilder: ReminderNotificationBuilder,
    private val preferenceStore: ReminderPreferenceStore,
) : ReminderScheduler {
    private val alarmManager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    override fun isExactAlarmAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return try {
            alarmManager.canScheduleExactAlarms()
        } catch (_: SecurityException) {
            false
        }
    }

    override suspend fun rescheduleAll(): ScheduleResult {
        val now = System.currentTimeMillis()
        preferenceStore.pruneDelivered(now)
        cancelAllScheduledAlarms()

        var scheduledHomework = 0
        var skippedExpired = 0
        var scheduledCourse = 0
        var scheduledNotes = 0

        // 备注提醒不依赖 active 学期，单独排期
        val dueNotes = homeworkNoteRepository.getScheduled(now, now + NOTE_FORECAST_MILLIS)
        for (note in dueNotes) {
            val triggerAt = note.remindAtEpochMillis ?: continue
            if (triggerAt <= now) continue
            scheduleAlarm(
                requestCode = requestCodeForNote(note.id),
                triggerAtMillis = triggerAt,
                dispatch = ReminderDispatch(ReminderKind.HOMEWORK_NOTE, note.id, triggerAt),
            )
            scheduledNotes++
        }

        val semester = semesterRepository.observeActive().first()
            ?: return ScheduleResult(0, 0, 0, isExactAlarmAllowed(), scheduledNotes)

        val tasks = reminderTaskRepository.getAll()
        for (task in tasks) {
            if (!task.enabled) continue
            val trigger = ReminderDateCalculator.homeworkTrigger(
                startDateEpochDay = semester.startDateEpochDay,
                targetWeek = task.targetWeek,
                targetWeekday = task.targetWeekday,
                offsetDays = task.offsetDays,
                remindTime = task.remindTime,
                nowMillis = now,
            ) ?: continue
            if (trigger.isExpired) {
                skippedExpired++
                continue
            }
            scheduleAlarm(
                requestCode = requestCodeForHomework(task.id),
                triggerAtMillis = trigger.triggerAtMillis,
                dispatch = ReminderDispatch(ReminderKind.HOMEWORK, task.id, trigger.triggerAtMillis),
            )
            scheduledHomework++
        }

        val timetable = loadActiveTimetable(semester, now)
        if (timetable != null) {
            val reminders = courseReminderRepository.getEnabled()
            val coursesById = timetable.courses.associateBy { it.id }
            for (reminder in reminders) {
                if (coursesById[reminder.courseId] == null) continue
                val trigger = ReminderDateCalculator.nextCourseTrigger(
                    reminder = reminder,
                    slots = timetable.slots,
                    periods = timetable.profileWithPeriods.periods,
                    semester = semester,
                    afterMillis = now,
                ) ?: continue
                scheduleCourseAlarm(reminder, trigger)
                scheduledCourse++
            }
        }

        return ScheduleResult(
            scheduledHomeworkCount = scheduledHomework,
            scheduledCourseCount = scheduledCourse,
            skippedExpiredCount = skippedExpired,
            exactAlarmUsed = isExactAlarmAllowed(),
            scheduledNoteCount = scheduledNotes,
        )
    }

    override suspend fun rescheduleCourseReminder(courseReminderId: Long, afterMillis: Long) {
        cancelAlarm(requestCodeForCourse(courseReminderId))
        val reminder = courseReminderRepository.getById(courseReminderId) ?: return
        if (!reminder.enabled) return
        val now = System.currentTimeMillis()
        val semester = semesterRepository.observeActive().first() ?: return
        val timetable = loadActiveTimetable(semester, now) ?: return
        val trigger = ReminderDateCalculator.nextCourseTrigger(
            reminder = reminder,
            slots = timetable.slots,
            periods = timetable.profileWithPeriods.periods,
            semester = semester,
            afterMillis = afterMillis,
        ) ?: return
        scheduleCourseAlarm(reminder, trigger)
    }

    override suspend fun scheduleTestReminder(delayMillis: Long) {
        val triggerAtMillis = System.currentTimeMillis() + delayMillis.coerceAtLeast(MIN_TEST_DELAY_MILLIS)
        scheduleAlarm(
            requestCode = REQUEST_CODE_TEST,
            triggerAtMillis = triggerAtMillis,
            dispatch = ReminderDispatch(ReminderKind.TEST, reminderId = 0L, triggerAtMillis = triggerAtMillis),
        )
    }

    override suspend fun handleReminder(dispatch: ReminderDispatch) {
        when (dispatch.kind) {
            ReminderKind.TEST -> {
                notificationBuilder.showTestAlarmReminder()
            }

            ReminderKind.HOMEWORK -> {
                val task = reminderTaskRepository.getById(dispatch.reminderId) ?: return
                if (!task.enabled) return
                val deliveryKey = "homework_${task.id}_${dispatch.triggerAtMillis}"
                if (preferenceStore.wasDelivered(deliveryKey)) return
                val course = task.courseId?.let { courseRepository.getById(it) }
                preferenceStore.markDelivered(deliveryKey, System.currentTimeMillis())
                notificationBuilder.showHomeworkReminder(task, course)
            }

            ReminderKind.COURSE -> {
                val reminder = courseReminderRepository.getById(dispatch.reminderId) ?: return
                val deliveryKey = "course_${reminder.id}_${dispatch.triggerAtMillis}"
                if (reminder.enabled && !preferenceStore.wasDelivered(deliveryKey)) {
                    val course = courseRepository.getById(reminder.courseId)
                    if (course != null) {
                        preferenceStore.markDelivered(deliveryKey, System.currentTimeMillis())
                        notificationBuilder.showCourseReminder(course)
                    }
                }
                val afterMillis = maxOf(
                    System.currentTimeMillis(),
                    dispatch.triggerAtMillis + RESCHEDULE_GUARD_MILLIS,
                )
                rescheduleCourseReminder(reminder.id, afterMillis)
            }

            ReminderKind.HOMEWORK_NOTE -> {
                val note = homeworkNoteRepository.getById(dispatch.reminderId) ?: return
                if (note.remindAtEpochMillis != dispatch.triggerAtMillis) return
                val deliveryKey = "homework_note_${note.id}_${dispatch.triggerAtMillis}"
                if (preferenceStore.wasDelivered(deliveryKey)) return
                preferenceStore.markDelivered(deliveryKey, System.currentTimeMillis())
                notificationBuilder.showHomeworkNoteReminder(note)
            }
        }
    }

    override suspend fun performFallbackCheck() {
        val now = System.currentTimeMillis()
        val lookbackStart = now - FALLBACK_LOOKBACK_MILLIS
        preferenceStore.pruneDelivered(now)

        homeworkNoteRepository.getScheduled(lookbackStart, now).forEach { note ->
            val triggerAt = note.remindAtEpochMillis ?: return@forEach
            val deliveryKey = "homework_note_${note.id}_$triggerAt"
            if (preferenceStore.wasDelivered(deliveryKey)) return@forEach
            preferenceStore.markDelivered(deliveryKey, now)
            notificationBuilder.showHomeworkNoteReminder(note)
        }

        val semester = semesterRepository.observeActive().first()
        if (semester != null) {
            val tasks = reminderTaskRepository.getAll()
            for (task in tasks) {
                if (!task.enabled) continue
                val trigger = ReminderDateCalculator.homeworkTrigger(
                    startDateEpochDay = semester.startDateEpochDay,
                    targetWeek = task.targetWeek,
                    targetWeekday = task.targetWeekday,
                    offsetDays = task.offsetDays,
                    remindTime = task.remindTime,
                    nowMillis = now,
                ) ?: continue
                if (trigger.triggerAtMillis !in lookbackStart..now) continue
                val deliveryKey = "homework_${task.id}_${trigger.triggerAtMillis}"
                if (preferenceStore.wasDelivered(deliveryKey)) continue
                val course = task.courseId?.let { courseRepository.getById(it) }
                preferenceStore.markDelivered(deliveryKey, now)
                notificationBuilder.showHomeworkReminder(task, course)
            }

            val timetable = loadActiveTimetable(semester, now)
            if (timetable != null) {
                val coursesById = timetable.courses.associateBy { it.id }
                val reminders = courseReminderRepository.getEnabled()
                for (reminder in reminders) {
                    val course = coursesById[reminder.courseId] ?: continue
                    val dueTriggers = ReminderDateCalculator.courseTriggersInRange(
                        reminder = reminder,
                        slots = timetable.slots,
                        periods = timetable.profileWithPeriods.periods,
                        semester = semester,
                        fromMillisInclusive = lookbackStart,
                        toMillisInclusive = now,
                    )
                    for (trigger in dueTriggers) {
                        val deliveryKey = "course_${reminder.id}_${trigger.triggerAtMillis}"
                        if (preferenceStore.wasDelivered(deliveryKey)) continue
                        preferenceStore.markDelivered(deliveryKey, now)
                        notificationBuilder.showCourseReminder(course)
                    }
                }
            }
        }

        rescheduleAll()
    }

    override fun ensureFallbackWork() {
        ReminderFallbackWorker.enqueue(context)
    }

    private suspend fun loadActiveTimetable(
        semester: Semester,
        nowMillis: Long,
    ): ActiveTimetable? {
        val todayEpochDay = EpochDayUtils.todayEpochDay(nowMillis)
        val current = scheduleProfileRepository
            .observeCurrent(semester.id, todayEpochDay)
            .first() ?: return null
        val courses = courseRepository.observeByProfile(current.profile.id).first()
            .filter { !it.isCustom }
        val slots = timeSlotRepository.observeByProfile(current.profile.id).first()
        return ActiveTimetable(
            profileWithPeriods = current,
            courses = courses,
            slots = slots,
        )
    }

    private fun scheduleCourseAlarm(reminder: CourseReminder, trigger: CourseTrigger) {
        scheduleAlarm(
            requestCode = requestCodeForCourse(reminder.id),
            triggerAtMillis = trigger.triggerAtMillis,
            dispatch = ReminderDispatch(
                kind = ReminderKind.COURSE,
                reminderId = reminder.id,
                triggerAtMillis = trigger.triggerAtMillis,
            ),
        )
    }

    private fun scheduleAlarm(
        requestCode: Int,
        triggerAtMillis: Long,
        dispatch: ReminderDispatch,
    ) {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_KIND, dispatch.kind.name)
            .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, dispatch.reminderId)
            .putExtra(ReminderReceiver.EXTRA_TRIGGER_AT, dispatch.triggerAtMillis)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (isExactAlarmAllowed()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
        preferenceStore.addScheduledRequestCode(requestCode)
    }

    private fun cancelAlarm(requestCode: Int) {
        cancelPendingIntent(requestCode)
        preferenceStore.removeScheduledRequestCode(requestCode)
    }

    private fun cancelPendingIntent(requestCode: Int) {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun cancelAllScheduledAlarms() {
        preferenceStore.getScheduledRequestCodes().forEach { code ->
            cancelPendingIntent(code)
        }
        preferenceStore.clearScheduledRequestCodes()
    }

    private fun requestCodeForHomework(taskId: Long): Int =
        REQUEST_CODE_HOMEWORK_BASE + (taskId % REQUEST_CODE_RANGE).toInt()

    private fun requestCodeForCourse(reminderId: Long): Int =
        REQUEST_CODE_COURSE_BASE + (reminderId % REQUEST_CODE_RANGE).toInt()

    private fun requestCodeForNote(noteId: Long): Int =
        REQUEST_CODE_NOTE_BASE + (noteId % REQUEST_CODE_RANGE).toInt()

    private data class ActiveTimetable(
        val profileWithPeriods: com.yifang.timetable.data.model.ScheduleProfileWithPeriods,
        val courses: List<Course>,
        val slots: List<TimeSlot>,
    )

    companion object {
        private const val REQUEST_CODE_HOMEWORK_BASE = 100_000
        private const val REQUEST_CODE_COURSE_BASE = 200_000
        private const val REQUEST_CODE_NOTE_BASE = 300_000
        private const val REQUEST_CODE_RANGE = 100_000L
        private const val REQUEST_CODE_TEST = 999_999
        private const val MIN_TEST_DELAY_MILLIS = 1_000L
        private const val RESCHEDULE_GUARD_MILLIS = 1_500L
        private const val FALLBACK_LOOKBACK_MILLIS = 30L * 60 * 1000
        private const val NOTE_FORECAST_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}