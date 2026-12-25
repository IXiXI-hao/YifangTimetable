package com.yifang.timetable.feature.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.CourseReminder
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.ReminderTask
import com.yifang.timetable.data.repository.CourseReminderRepository
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.ReminderTaskRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import com.yifang.timetable.feature.reminder.model.CourseReminderDialogState
import com.yifang.timetable.feature.reminder.model.HomeworkTaskDraft
import com.yifang.timetable.feature.reminder.model.ReminderEvent
import com.yifang.timetable.feature.reminder.model.ReminderTimetableSnapshot
import com.yifang.timetable.feature.reminder.model.ReminderTransientState
import com.yifang.timetable.feature.reminder.model.ReminderUiState
import com.yifang.timetable.feature.reminder.model.ReminderUiStateBuilder
import com.yifang.timetable.feature.reminder.scheduler.ReminderDateCalculator
import com.yifang.timetable.feature.reminder.scheduler.ReminderNotificationBuilder
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val reminderTaskRepository: ReminderTaskRepository,
    private val courseReminderRepository: CourseReminderRepository,
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationBuilder: ReminderNotificationBuilder,
) : ViewModel() {
    private val nowFlow = MutableStateFlow(System.currentTimeMillis())

    private val transientFlow = MutableStateFlow(
        ReminderTransientState(
            exactAlarmAllowed = reminderScheduler.isExactAlarmAllowed(),
            notificationsEnabled = notificationBuilder.hasNotificationPermission(),
        ),
    )

    private val todayEpochDayFlow: Flow<Long> = nowFlow
        .map { EpochDayUtils.todayEpochDay(it) }
        .distinctUntilChanged()

    private val activeTimetableFlow: Flow<ReminderTimetableSnapshot> = combine(
        semesterRepository.observeActive(),
        todayEpochDayFlow,
    ) { semester, todayEpochDay ->
        semester to todayEpochDay
    }.flatMapLatest { (semester, todayEpochDay) ->
        if (semester == null) {
            flowOf(
                ReminderTimetableSnapshot(
                    semester = null,
                    todayEpochDay = todayEpochDay,
                    profileWithPeriods = null,
                    courses = emptyList(),
                    slots = emptyList(),
                ),
            )
        } else {
            scheduleProfileRepository.observeCurrent(semester.id, todayEpochDay)
                .flatMapLatest { current ->
                    val profileId = current?.profile?.id
                    if (current == null || profileId == null) {
                        flowOf(
                            ReminderTimetableSnapshot(
                                semester = semester,
                                todayEpochDay = todayEpochDay,
                                profileWithPeriods = null,
                                courses = emptyList(),
                                slots = emptyList(),
                            ),
                        )
                    } else {
                        combine(
                            courseRepository.observeByProfile(profileId),
                            timeSlotRepository.observeByProfile(profileId),
                        ) { courses, slots ->
                            ReminderTimetableSnapshot(
                                semester = semester,
                                todayEpochDay = todayEpochDay,
                                profileWithPeriods = current,
                                courses = courses,
                                slots = slots,
                            )
                        }
                    }
                }
        }
    }

    val uiState: kotlinx.coroutines.flow.StateFlow<ReminderUiState> = combine(
        activeTimetableFlow,
        reminderTaskRepository.observeAll(),
        courseReminderRepository.observeAll(),
        nowFlow,
        transientFlow,
    ) { snapshot, tasks, courseReminders, nowMillis, transient ->
        ReminderUiStateBuilder.build(
            snapshot = snapshot,
            tasks = tasks,
            courseReminders = courseReminders,
            nowMillis = nowMillis,
            transient = transient,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReminderUiState(isLoading = true),
    )

    init {
        reminderScheduler.ensureFallbackWork()
        refreshSystemState()
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                nowFlow.value = System.currentTimeMillis()
            }
        }
    }

    fun onEvent(event: ReminderEvent) {
        when (event) {
            ReminderEvent.RefreshSystemState -> refreshSystemState()

            is ReminderEvent.NotificationPermissionResult -> {
                refreshSystemState()
                updateTransient {
                    it.copy(
                        message = if (event.granted) {
                            "通知权限已开启，可以点击「测试提醒」验证"
                        } else {
                            "通知权限被拒绝，提醒无法在状态栏显示，可到系统设置中开启"
                        },
                    )
                }
            }

            ReminderEvent.NewHomeworkClicked -> updateTransient {
                it.copy(homeworkDialog = HomeworkTaskDraft())
            }

            is ReminderEvent.EditHomeworkClicked -> viewModelScope.launch {
                val rows = event.taskIds.mapNotNull { reminderTaskRepository.getById(it) }
                val first = rows.firstOrNull() ?: return@launch
                val offsetsText = rows
                    .map { it.offsetDays }
                    .distinct()
                    .sorted()
                    .joinToString(",")
                updateTransient {
                    it.copy(
                        homeworkDialog = HomeworkTaskDraft(
                            editingTaskIds = rows.map { row -> row.id },
                            title = first.title,
                            targetWeek = first.targetWeek.toString(),
                            targetWeekday = first.targetWeekday,
                            offsetsText = offsetsText,
                            remindTime = first.remindTime,
                            enabled = rows.any { row -> row.enabled },
                            courseId = first.courseId,
                        ),
                    )
                }
            }

            is ReminderEvent.HomeworkTitleChanged -> updateHomeworkDraft {
                copy(title = event.value, error = null)
            }

            is ReminderEvent.HomeworkWeekChanged -> updateHomeworkDraft {
                copy(targetWeek = event.value, error = null)
            }

            is ReminderEvent.HomeworkWeekdaySelected -> updateHomeworkDraft {
                copy(targetWeekday = event.weekday, error = null)
            }

            is ReminderEvent.HomeworkOffsetsChanged -> updateHomeworkDraft {
                copy(offsetsText = event.value, error = null)
            }

            is ReminderEvent.HomeworkTimeChanged -> updateHomeworkDraft {
                copy(remindTime = event.value, error = null)
            }

            is ReminderEvent.HomeworkEnabledChanged -> updateHomeworkDraft {
                copy(enabled = event.enabled)
            }

            is ReminderEvent.HomeworkCourseSelected -> updateHomeworkDraft {
                copy(courseId = event.courseId)
            }

            ReminderEvent.SaveHomeworkClicked -> saveHomework()

            ReminderEvent.HomeworkDialogDismissed -> updateTransient {
                it.copy(homeworkDialog = null)
            }

            is ReminderEvent.ToggleHomeworkGroup -> viewModelScope.launch {
                if (event.taskIds.isEmpty()) return@launch
                updateTransient { it.copy(isSaving = true) }
                val rows = event.taskIds.mapNotNull { reminderTaskRepository.getById(it) }
                rows.forEach { task ->
                    reminderTaskRepository.save(task.copy(enabled = event.enabled))
                }
                val result = runCatching { reminderScheduler.rescheduleAll() }.getOrNull()
                refreshSystemState()
                val stateText = if (event.enabled) "已启用" else "已停用"
                val message = if (result != null) {
                    "${stateText}作业提醒并重新调度：${result.scheduledHomeworkCount} 条已调度，${result.skippedExpiredCount} 条已过期跳过"
                } else {
                    "${stateText}作业提醒并重新调度"
                }
                updateTransient { it.copy(isSaving = false, message = message) }
            }

            is ReminderEvent.DeleteHomeworkGroup -> viewModelScope.launch {
                if (event.taskIds.isEmpty()) return@launch
                updateTransient { it.copy(isSaving = true) }
                reminderTaskRepository.deleteByIds(event.taskIds)
                runCatching { reminderScheduler.rescheduleAll() }
                refreshSystemState()
                updateTransient {
                    it.copy(isSaving = false, message = "已删除作业提醒并重新调度")
                }
            }

            is ReminderEvent.ToggleCourseReminder -> viewModelScope.launch {
                updateTransient { it.copy(isSaving = true) }
                val existing = courseReminderRepository.getByCourseId(event.courseId)
                if (existing == null && event.enabled) {
                    courseReminderRepository.save(
                        CourseReminder(
                            courseId = event.courseId,
                            offsetMinutes = CourseReminder.DEFAULT_OFFSET_MINUTES,
                            enabled = true,
                        ),
                    )
                } else if (existing != null) {
                    courseReminderRepository.save(existing.copy(enabled = event.enabled))
                }
                runCatching { reminderScheduler.rescheduleAll() }
                refreshSystemState()
                val stateText = if (event.enabled) "已启用" else "已停用"
                updateTransient {
                    it.copy(isSaving = false, message = "${stateText}课前提醒并重新调度")
                }
            }

            is ReminderEvent.CourseReminderEditClicked -> viewModelScope.launch {
                val courseName = courseRepository.getById(event.courseId)?.name ?: "课程"
                val existing = courseReminderRepository.getByCourseId(event.courseId)
                updateTransient {
                    it.copy(
                        courseReminderDialog = CourseReminderDialogState(
                            courseId = event.courseId,
                            courseName = courseName,
                            offsetText = (existing?.offsetMinutes ?: CourseReminder.DEFAULT_OFFSET_MINUTES).toString(),
                            enabled = existing?.enabled ?: true,
                        ),
                    )
                }
            }

            is ReminderEvent.CourseReminderOffsetChanged -> updateTransient {
                it.copy(
                    courseReminderDialog = it.courseReminderDialog?.copy(
                        offsetText = event.value,
                        error = null,
                    ),
                )
            }

            is ReminderEvent.CourseReminderEnabledChanged -> updateTransient {
                it.copy(
                    courseReminderDialog = it.courseReminderDialog?.copy(enabled = event.enabled),
                )
            }

            ReminderEvent.SaveCourseReminderClicked -> saveCourseReminder()

            ReminderEvent.CourseReminderDialogDismissed -> updateTransient {
                it.copy(courseReminderDialog = null)
            }

            ReminderEvent.TestReminderClicked -> {
                refreshSystemState()
                if (!notificationBuilder.hasNotificationPermission()) {
                    updateTransient {
                        it.copy(message = "通知权限未开启，请先点击「开启通知」后再测试")
                    }
                } else {
                    viewModelScope.launch {
                        reminderScheduler.scheduleTestReminder(TEST_REMINDER_DELAY_MILLIS)
                        refreshSystemState()
                        val modeText = if (reminderScheduler.isExactAlarmAllowed()) {
                            "精确闹钟"
                        } else {
                            "setAndAllowWhileIdle 降级"
                        }
                        updateTransient {
                            it.copy(message = "测试提醒已安排，约 5 秒后弹出通知（$modeText）")
                        }
                    }
                }
            }

            ReminderEvent.MessageDismissed -> updateTransient { it.copy(message = null) }
        }
    }

    private fun saveHomework() {
        val draft = transientFlow.value.homeworkDialog ?: return
        val validation = validateHomeworkDraft(draft)
        if (validation.error != null) {
            updateTransient { it.copy(homeworkDialog = draft.copy(error = validation.error)) }
            return
        }
        viewModelScope.launch {
            updateTransient { it.copy(isSaving = true) }
            val result = runCatching { saveHomeworkGroup(draft, validation) }
            result.onFailure { error ->
                updateTransient {
                    it.copy(
                        isSaving = false,
                        homeworkDialog = draft.copy(error = error.message ?: "保存失败，请重试"),
                    )
                }
                return@launch
            }
            val scheduleResult = runCatching { reminderScheduler.rescheduleAll() }.getOrNull()
            refreshSystemState()
            val scheduleSuffix = if (scheduleResult != null) {
                "：${scheduleResult.scheduledHomeworkCount} 条已调度，${scheduleResult.skippedExpiredCount} 条已过期跳过"
            } else {
                ""
            }
            updateTransient {
                it.copy(
                    isSaving = false,
                    homeworkDialog = null,
                    message = "作业提醒已保存并重新调度$scheduleSuffix",
                )
            }
        }
    }

    private fun saveCourseReminder() {
        val dialog = transientFlow.value.courseReminderDialog ?: return
        val offset = dialog.offsetText.trim().toIntOrNull()
        if (offset == null || offset !in 0..1440) {
            updateTransient {
                it.copy(
                    courseReminderDialog = dialog.copy(error = "提前分钟数需为 0–1440 的整数"),
                )
            }
            return
        }
        viewModelScope.launch {
            updateTransient { it.copy(isSaving = true) }
            val existing = courseReminderRepository.getByCourseId(dialog.courseId)
            courseReminderRepository.save(
                CourseReminder(
                    id = existing?.id ?: 0L,
                    courseId = dialog.courseId,
                    offsetMinutes = offset,
                    enabled = dialog.enabled,
                ),
            )
            runCatching { reminderScheduler.rescheduleAll() }
            refreshSystemState()
            updateTransient {
                it.copy(
                    isSaving = false,
                    courseReminderDialog = null,
                    message = "《${dialog.courseName}》课前提醒已保存并重新调度",
                )
            }
        }
    }

    private suspend fun saveHomeworkGroup(
        draft: HomeworkTaskDraft,
        validation: ValidatedHomeworkDraft,
    ) {
        val existingRows = draft.editingTaskIds.mapNotNull { reminderTaskRepository.getById(it) }
        val offsets = validation.offsets.distinct().sorted()
        for ((index, offset) in offsets.withIndex()) {
            val existing = existingRows.getOrNull(index)
            reminderTaskRepository.save(
                ReminderTask(
                    id = existing?.id ?: 0L,
                    title = validation.title,
                    targetWeek = validation.targetWeek,
                    targetWeekday = validation.targetWeekday,
                    offsetDays = offset,
                    remindTime = validation.remindTime,
                    enabled = validation.enabled,
                    courseId = validation.courseId,
                ),
            )
        }
        if (existingRows.size > offsets.size) {
            reminderTaskRepository.deleteByIds(existingRows.drop(offsets.size).map { it.id })
        }
    }

    private fun validateHomeworkDraft(draft: HomeworkTaskDraft): ValidatedHomeworkDraft {
        val title = draft.title.trim()
        if (title.isEmpty()) return ValidatedHomeworkDraft(error = "请输入作业标题")
        val week = draft.targetWeek.trim().toIntOrNull()
        if (week == null || week !in 1..30) {
            return ValidatedHomeworkDraft(error = "目标周次需为 1–30 的整数")
        }
        if (draft.targetWeekday !in 1..7) {
            return ValidatedHomeworkDraft(error = "请选择目标星期")
        }
        val tokens = draft.offsetsText
            .split(Regex("[,，\\s]+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ValidatedHomeworkDraft(error = "请至少填写一个提前天数")
        val offsets = mutableListOf<Int>()
        for (token in tokens) {
            val value = token.toIntOrNull()
                ?: return ValidatedHomeworkDraft(error = "提前天数需为 0–30 的整数，多个值用逗号分隔")
            if (value !in 0..30) {
                return ValidatedHomeworkDraft(error = "提前天数需为 0–30 的整数")
            }
            offsets += value
        }
        val remindTime = ReminderDateCalculator.normalizeRemindTime(draft.remindTime)
            ?: return ValidatedHomeworkDraft(error = "提醒时间格式应为 HH:mm（例如 20:00）")
        return ValidatedHomeworkDraft(
            title = title,
            targetWeek = week,
            targetWeekday = draft.targetWeekday,
            offsets = offsets,
            remindTime = remindTime,
            enabled = draft.enabled,
            courseId = draft.courseId,
        )
    }

    private fun refreshSystemState() {
        transientFlow.update {
            it.copy(
                exactAlarmAllowed = reminderScheduler.isExactAlarmAllowed(),
                notificationsEnabled = notificationBuilder.hasNotificationPermission(),
            )
        }
        nowFlow.value = System.currentTimeMillis()
    }

    private fun updateHomeworkDraft(transform: HomeworkTaskDraft.() -> HomeworkTaskDraft) {
        updateTransient { state ->
            val dialog = state.homeworkDialog ?: return@updateTransient state
            state.copy(homeworkDialog = dialog.transform())
        }
    }

    private fun updateTransient(transform: (ReminderTransientState) -> ReminderTransientState) {
        transientFlow.update(transform)
    }

    private data class ValidatedHomeworkDraft(
        val title: String = "",
        val targetWeek: Int = 1,
        val targetWeekday: Int = 1,
        val offsets: List<Int> = emptyList(),
        val remindTime: String = "20:00",
        val enabled: Boolean = true,
        val courseId: Long? = null,
        val error: String? = null,
    )

    private companion object {
        const val TEST_REMINDER_DELAY_MILLIS = 5_000L
    }
}