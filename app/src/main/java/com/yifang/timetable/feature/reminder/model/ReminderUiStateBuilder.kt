package com.yifang.timetable.feature.reminder.model

import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.CourseReminder
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.ReminderTask
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.feature.reminder.scheduler.ReminderDateCalculator

internal data class ReminderTimetableSnapshot(
    val semester: Semester?,
    val todayEpochDay: Long,
    val profileWithPeriods: ScheduleProfileWithPeriods?,
    val courses: List<Course>,
    val slots: List<TimeSlot>,
)

internal object ReminderUiStateBuilder {
    private data class GroupKey(
        val title: String,
        val targetWeek: Int,
        val targetWeekday: Int,
        val remindTime: String,
        val courseId: Long?,
    )

    fun build(
        snapshot: ReminderTimetableSnapshot,
        tasks: List<ReminderTask>,
        courseReminders: List<CourseReminder>,
        nowMillis: Long,
        transient: ReminderTransientState,
    ): ReminderUiState {
        val coursesById = snapshot.courses.associateBy { it.id }
        val semester = snapshot.semester
        val todayText = "${EpochDayUtils.formatIsoDate(snapshot.todayEpochDay)} " +
            ReminderDateCalculator.weekdayLabel(
                ReminderDateCalculator.dayOfWeekFromEpochDay(snapshot.todayEpochDay),
            )
        val semesterSummary = if (semester == null) {
            "未设置学期，无法计算提醒日期"
        } else {
            "当前学期：${semester.name} · 开学 ${EpochDayUtils.formatIsoDate(semester.startDateEpochDay)} · 共${semester.totalWeeks}周"
        }
        val schedulerMode = if (transient.exactAlarmAllowed) {
            "提醒方式：准点闹钟，系统延迟时由后台补检一次"
        } else {
            "提醒可能延迟：未开启准点闹钟时，系统会在约 15 分钟内补检一次"
        }

        val homeworkGroups = tasks
            .groupBy {
                GroupKey(
                    title = it.title.trim(),
                    targetWeek = it.targetWeek,
                    targetWeekday = it.targetWeekday,
                    remindTime = it.remindTime,
                    courseId = it.courseId,
                )
            }
            .map { (key, rows) ->
                val sortedRows = rows.sortedWith(compareBy({ it.offsetDays }, { it.id }))
                val triggers = sortedRows.map { task ->
                    val offsetLabel = if (task.offsetDays == 0) "当天" else "提前${task.offsetDays}天"
                    when {
                        semester == null -> HomeworkTriggerUi(
                            taskId = task.id,
                            offsetDays = task.offsetDays,
                            offsetLabel = offsetLabel,
                            triggerDateTimeText = "未设置学期，无法计算触发日期",
                            statusText = "无法调度",
                            isExpired = false,
                        )

                        else -> {
                            val trigger = ReminderDateCalculator.homeworkTrigger(
                                startDateEpochDay = semester.startDateEpochDay,
                                targetWeek = task.targetWeek,
                                targetWeekday = task.targetWeekday,
                                offsetDays = task.offsetDays,
                                remindTime = task.remindTime,
                                nowMillis = nowMillis,
                            )
                            when {
                                trigger == null -> HomeworkTriggerUi(
                                    taskId = task.id,
                                    offsetDays = task.offsetDays,
                                    offsetLabel = offsetLabel,
                                    triggerDateTimeText = "提醒时间格式无效",
                                    statusText = "无法调度",
                                    isExpired = false,
                                )

                                trigger.isExpired -> HomeworkTriggerUi(
                                    taskId = task.id,
                                    offsetDays = task.offsetDays,
                                    offsetLabel = offsetLabel,
                                    triggerDateTimeText = trigger.triggerDateTimeText,
                                    statusText = if (task.enabled) "已过期" else "已过期 · 已停用",
                                    isExpired = true,
                                )

                                !task.enabled -> HomeworkTriggerUi(
                                    taskId = task.id,
                                    offsetDays = task.offsetDays,
                                    offsetLabel = offsetLabel,
                                    triggerDateTimeText = trigger.triggerDateTimeText,
                                    statusText = "已停用",
                                    isExpired = false,
                                )

                                else -> HomeworkTriggerUi(
                                    taskId = task.id,
                                    offsetDays = task.offsetDays,
                                    offsetLabel = offsetLabel,
                                    triggerDateTimeText = trigger.triggerDateTimeText,
                                    statusText = "待提醒",
                                    isExpired = false,
                                )
                            }
                        }
                    }
                }
                HomeworkTaskGroupUi(
                    key = "${key.title}|${key.targetWeek}|${key.targetWeekday}|${key.remindTime}|${key.courseId ?: -1}",
                    title = key.title,
                    targetWeek = key.targetWeek,
                    targetWeekday = key.targetWeekday,
                    remindTime = key.remindTime,
                    enabled = sortedRows.any { it.enabled },
                    courseId = key.courseId,
                    courseName = key.courseId?.let { coursesById[it]?.name ?: "关联课程已不存在" },
                    taskIds = sortedRows.map { it.id },
                    triggers = triggers,
                )
            }
            .sortedWith(
                compareBy<HomeworkTaskGroupUi>(
                    { it.targetWeek },
                    { it.targetWeekday },
                    { it.remindTime },
                    { it.title },
                ),
            )

        val remindersByCourseId = courseReminders.associateBy { it.courseId }
        val courseUiList = snapshot.courses
            .filter { !it.isCustom }
            .sortedBy { it.id }
            .map { course ->
                val reminder = remindersByCourseId[course.id]
                val offsetMinutes = reminder?.offsetMinutes ?: CourseReminder.DEFAULT_OFFSET_MINUTES
                val nextTriggerText = when {
                    reminder == null || !reminder.enabled -> ""
                    semester == null -> "未设置学期，无法计算下次提醒"
                    snapshot.profileWithPeriods == null -> "当前日期无生效作息方案"
                    else -> {
                        val trigger = ReminderDateCalculator.nextCourseTrigger(
                            reminder = reminder,
                            slots = snapshot.slots,
                            periods = snapshot.profileWithPeriods.periods,
                            semester = semester,
                            afterMillis = nowMillis,
                        )
                        if (trigger == null) {
                            "本学期暂无后续课次"
                        } else {
                            "下次提醒：${trigger.triggerDateTimeText} · 上课 ${trigger.classDateText} ${trigger.classStartTimeText}"
                        }
                    }
                }
                CourseReminderUi(
                    courseId = course.id,
                    courseName = course.name,
                    teacher = course.teacher,
                    location = course.location,
                    colorHex = course.colorHex,
                    hasReminder = reminder != null,
                    enabled = reminder?.enabled == true,
                    offsetMinutes = offsetMinutes,
                    nextTriggerText = nextTriggerText,
                )
            }

        return ReminderUiState(
            isLoading = false,
            todayText = todayText,
            semesterSummaryText = semesterSummary,
            schedulerModeText = schedulerMode,
            exactAlarmAllowed = transient.exactAlarmAllowed,
            notificationsEnabled = transient.notificationsEnabled,
            homeworkGroups = homeworkGroups,
            courseReminders = courseUiList,
            availableCourses = snapshot.courses.filter { !it.isCustom }.sortedBy { it.id }.map { CourseOption(it.id, it.name) },
            totalHomeworkRules = tasks.size,
            message = transient.message,
            isSaving = transient.isSaving,
            homeworkDialog = transient.homeworkDialog,
            courseReminderDialog = transient.courseReminderDialog,
        )
    }
}