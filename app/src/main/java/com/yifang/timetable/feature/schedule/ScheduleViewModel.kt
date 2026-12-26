package com.yifang.timetable.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.CurrentScheduleResolver
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.SemesterCalculator
import com.yifang.timetable.data.model.SemesterPhase
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterArchiveCoordinator
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import com.yifang.timetable.feature.schedule.model.EditorItemType
import com.yifang.timetable.feature.schedule.model.ScheduleEditorDraft
import com.yifang.timetable.feature.schedule.model.ScheduleEvent
import com.yifang.timetable.feature.schedule.model.ScheduleUiState
import com.yifang.timetable.feature.today.model.NowSnapshot
import com.yifang.timetable.feature.today.model.TodayScreenPhase
import com.yifang.timetable.feature.today.model.TodayScheduleCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private data class ResolvedSchedule(
    val semester: Semester,
    val current: ScheduleProfileWithPeriods?,
    val matchedByDate: Boolean,
)

private data class ScheduleSnapshot(
    val semester: Semester?,
    val current: ScheduleProfileWithPeriods?,
    val matchedByDate: Boolean,
    val courses: List<Course>,
    val slots: List<TimeSlot>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
    private val editorRepository: ScheduleEditorRepository,
    private val reminderScheduler: ReminderScheduler,
    private val currentScheduleResolver: CurrentScheduleResolver,
    private val archiveCoordinator: SemesterArchiveCoordinator,
) : ViewModel() {
    private val nowFlow = MutableStateFlow(NowSnapshot.now())
    private val selectedWeekOverrideFlow = MutableStateFlow<Int?>(null)
    private val guideDismissedFlow = MutableStateFlow(false)
    private val editorDraftFlow = MutableStateFlow<ScheduleEditorDraft?>(null)
    private val confirmDeleteFlow = MutableStateFlow<Long?>(null)
    private val messageFlow = MutableStateFlow<String?>(null)

    private val timetableFlow: Flow<ScheduleSnapshot> = combine(
        semesterRepository.observeActive(),
        nowFlow.map { it.epochDay }.distinctUntilChanged(),
    ) { semester, todayEpochDay ->
        semester to todayEpochDay
    }.flatMapLatest { (semester, todayEpochDay) ->
        if (semester == null) {
            flowOf(
                ScheduleSnapshot(null, null, false, emptyList(), emptyList()),
            )
        } else {
            scheduleProfileRepository.observeBySemesterWithPeriods(semester.id)
                .map { profiles ->
                    val resolved = currentScheduleResolver.resolve(
                        profiles = profiles.map { it.profile },
                        todayEpochDay = todayEpochDay,
                    )
                    val current = resolved?.let { r ->
                        profiles.firstOrNull { it.profile.id == r.profile.id }
                    }
                    ResolvedSchedule(semester, current, resolved?.matchedByDate ?: false)
                }
                .flatMapLatest { resolved ->
                    val profileId = resolved.current?.profile?.id
                    if (profileId == null) {
                        flowOf(
                            ScheduleSnapshot(
                                resolved.semester,
                                null,
                                false,
                                emptyList(),
                                emptyList(),
                            ),
                        )
                    } else {
                        combine(
                            courseRepository.observeByProfile(profileId),
                            timeSlotRepository.observeByProfile(profileId),
                        ) { courses, slots ->
                            ScheduleSnapshot(
                                resolved.semester,
                                resolved.current,
                                resolved.matchedByDate,
                                courses,
                                slots,
                            )
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<ScheduleUiState> = combine(
        timetableFlow,
        nowFlow,
        selectedWeekOverrideFlow,
        guideDismissedFlow,
        editorDraftFlow,
        confirmDeleteFlow,
        messageFlow,
    ) { flows ->
        buildState(
            snapshot = flows[0] as ScheduleSnapshot,
            now = flows[1] as NowSnapshot,
            selectedWeek = flows[2] as Int?,
            guideDismissed = flows[3] as Boolean,
            editor = flows[4] as ScheduleEditorDraft?,
            confirmDelete = flows[5] as Long?,
            message = flows[6] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScheduleUiState(),
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(REFRESH_INTERVAL_MS)
                nowFlow.value = NowSnapshot.now()
            }
        }
    }

    fun ensureArchived() {
        viewModelScope.launch {
            archiveCoordinator.ensureArchived(nowFlow.value.epochDay)
        }
    }

    fun onEvent(event: ScheduleEvent) {
        when (event) {
            ScheduleEvent.PreviousWeek -> {
                val week = uiState.value.week
                if (week.canGoPrevious) selectedWeekOverrideFlow.value = week.weekNumber - 1
            }

            ScheduleEvent.NextWeek -> {
                val week = uiState.value.week
                if (week.canGoNext) selectedWeekOverrideFlow.value = week.weekNumber + 1
            }

            ScheduleEvent.BackToCurrentWeek -> selectedWeekOverrideFlow.value = null

            is ScheduleEvent.CellTapped -> {
                editorDraftFlow.value = newDraft(event.dayOfWeek, event.period, event.period)
            }

            is ScheduleEvent.DraftForSelection -> {
                editorDraftFlow.value = newDraft(event.dayOfWeek, event.startPeriod, event.endPeriod)
            }

            is ScheduleEvent.BlockClicked -> openEditorFor(event.courseId, event.slotId)

            ScheduleEvent.EditorDismissed -> editorDraftFlow.value = null

            is ScheduleEvent.DraftChanged -> editorDraftFlow.value = event.draft

            ScheduleEvent.SaveClicked -> saveDraft()

            ScheduleEvent.DeleteClicked -> {
                editorDraftFlow.value?.editingCourseId?.let { confirmDeleteFlow.value = it }
            }

            ScheduleEvent.ConfirmDelete -> confirmDelete()

            ScheduleEvent.GuideDismissed -> guideDismissedFlow.value = true

            ScheduleEvent.MessageDismissed -> messageFlow.value = null
        }
    }

    private fun newDraft(dayOfWeek: Int, startPeriod: Int, endPeriod: Int): ScheduleEditorDraft {
        val maxPeriod = currentSnapshot().current?.periods?.maxOfOrNull { it.periodNumber ?: 0 } ?: 24
        val lo = startPeriod.coerceIn(1, maxPeriod)
        val hi = endPeriod.coerceIn(1, maxPeriod)
        val totalWeeks = uiState.value.totalWeeks.coerceIn(1, 30)
        return ScheduleEditorDraft(
            dayOfWeek = dayOfWeek.coerceIn(1, 7),
            startPeriod = minOf(lo, hi),
            endPeriod = maxOf(lo, hi),
            startWeek = 1,
            endWeek = totalWeeks,
        )
    }

    private fun openEditorFor(courseId: Long, slotId: Long) {
        viewModelScope.launch {
            val course = courseRepository.getById(courseId) ?: return@launch
            val slots = timeSlotRepository.observeByCourse(courseId).first()
            val slot = slots.firstOrNull { it.id == slotId } ?: slots.firstOrNull()
            val draft = ScheduleEditorDraft(
                editingCourseId = course.id,
                editingSlotId = slot?.id,
                itemType = if (course.isCustom) EditorItemType.EVENT else EditorItemType.COURSE,
                name = course.name,
                teacher = course.teacher.orEmpty(),
                location = course.location.orEmpty(),
                dayOfWeek = slot?.dayOfWeek ?: 1,
                startPeriod = slot?.startPeriod ?: 1,
                endPeriod = slot?.endPeriod ?: 1,
                weekType = slot?.weekType ?: WeekType.ALL,
                startWeek = slot?.startWeek ?: 1,
                endWeek = slot?.endWeek ?: 1,
                customWeeksText = slot?.customWeeks?.joinToString(",") ?: "",
                colorHex = course.colorHex,
                existingSlotCount = slots.size,
            )
            editorDraftFlow.value = draft
        }
    }

    private fun saveDraft() {
        val draft = editorDraftFlow.value ?: return
        val validation = validateDraft(draft)
        if (validation != null) {
            editorDraftFlow.value = draft.copy(error = validation)
            return
        }
        val snapshot = currentSnapshot()
        val profileId = snapshot.current?.profile?.id ?: return
        viewModelScope.launch {
            runCatching {
                if (draft.editingCourseId == null) {
                    editorRepository.add(draft, profileId)
                } else {
                    editorRepository.update(draft, profileId)
                }
                runCatching { reminderScheduler.rescheduleAll() }
            }.onSuccess {
                editorDraftFlow.value = null
                messageFlow.value = if (draft.isEvent) "日程已保存" else "课程已保存"
            }.onFailure { error ->
                editorDraftFlow.value = draft.copy(error = error.message ?: "保存失败，请重试")
            }
        }
    }

    private fun confirmDelete() {
        val courseId = confirmDeleteFlow.value ?: return
        viewModelScope.launch {
            runCatching {
                editorRepository.delete(courseId)
                runCatching { reminderScheduler.rescheduleAll() }
            }
            editorDraftFlow.value = null
            confirmDeleteFlow.value = null
            messageFlow.value = "已删除"
        }
    }

    private fun currentSnapshot(): ScheduleSnapshot = timetableSnapshot

    private var timetableSnapshot: ScheduleSnapshot = ScheduleSnapshot(null, null, false, emptyList(), emptyList())

    private fun buildState(
        snapshot: ScheduleSnapshot,
        now: NowSnapshot,
        selectedWeek: Int?,
        guideDismissed: Boolean,
        editor: ScheduleEditorDraft?,
        confirmDelete: Long?,
        message: String?,
    ): ScheduleUiState {
        timetableSnapshot = snapshot
        val semester = snapshot.semester
        val current = snapshot.current
        if (semester == null) {
            return ScheduleUiState(
                isLoading = false,
                phase = TodayScreenPhase.NO_SEMESTER,
                phaseTitle = "尚未设置学期",
                phaseDetail = "请先到「设置 → 学期设置」填写开学日期与总周数。",
                editorDraft = editor,
                confirmDeleteCourseId = confirmDelete,
                message = message,
            )
        }
        val status = SemesterCalculator.status(semester, now.epochDay)
        if (status.phase == SemesterPhase.NOT_STARTED) {
            return ScheduleUiState(
                isLoading = false,
                phase = TodayScreenPhase.NOT_STARTED,
                phaseTitle = "未开学",
                phaseDetail = status.detailText,
                totalWeeks = semester.totalWeeks,
                currentWeek = status.currentWeek,
                showImportEntry = !snapshot.courses.isNotEmpty(),
                editorDraft = editor,
                confirmDeleteCourseId = confirmDelete,
                message = message,
            )
        }
        if (status.phase == SemesterPhase.FINISHED) {
            val finishedProfile = current?.profile
            if (current == null || finishedProfile == null) {
                return ScheduleUiState(
                    isLoading = false,
                    phase = TodayScreenPhase.FINISHED,
                    phaseTitle = "本学期已经结束",
                    phaseDetail = "当前没有可用的作息方案，请到「设置 → 作息方案」查看。",
                    totalWeeks = semester.totalWeeks,
                    currentWeek = status.currentWeek,
                    editorDraft = editor,
                    confirmDeleteCourseId = confirmDelete,
                    message = message,
                )
            }
            val regularPeriods = current.periods
                .filter { it.category == SchedulePeriodCategory.REGULAR && it.periodNumber != null }
                .sortedBy { it.periodNumber }
            val periodByNumber = regularPeriods.associateBy { it.periodNumber!! }
            val courseById = snapshot.courses.associateBy { it.id }
            val finishedSelected = (selectedWeek ?: semester.totalWeeks).coerceIn(
                1,
                semester.totalWeeks,
            )
            val finishedWeek = TodayScheduleCalculator.buildWeekView(
                semester = semester,
                currentWeek = -1,
                selectedWeek = finishedSelected,
                now = now,
                periodByNumber = periodByNumber,
                regularPeriods = regularPeriods,
                slots = snapshot.slots,
                courseById = courseById,
                ongoingIds = emptySet(),
                nextId = null,
            ).copy(isCurrentWeek = false, todayColumnDayOfWeek = null)
            val finishedHasAnyItem = snapshot.courses.isNotEmpty()
            return ScheduleUiState(
                isLoading = false,
                phase = TodayScreenPhase.FINISHED,
                phaseTitle = "本学期已经结束",
                phaseDetail = "可以好好休息啦；新学期设置可在「课表」页角落或「设置 → 历往学期」进入。",
                totalWeeks = semester.totalWeeks,
                currentWeek = status.currentWeek,
                isManualOverride = status.isManualOverride,
                week = finishedWeek,
                showGuide = !guideDismissed && !finishedHasAnyItem,
                hasAnyItem = finishedHasAnyItem,
                editorDraft = editor,
                confirmDeleteCourseId = confirmDelete,
                message = message,
            )
        }
        val profile = current?.profile
        if (current == null || profile == null) {
            return ScheduleUiState(
                isLoading = false,
                phase = TodayScreenPhase.NO_PROFILE,
                phaseTitle = "暂无生效作息方案",
                phaseDetail = "当前没有可用的作息方案，请到「设置 → 作息方案」新建或激活一套方案。",
                totalWeeks = semester.totalWeeks,
                currentWeek = status.currentWeek,
                editorDraft = editor,
                confirmDeleteCourseId = confirmDelete,
                message = message,
            )
        }

        val regularPeriods = current.periods
            .filter { it.category == SchedulePeriodCategory.REGULAR && it.periodNumber != null }
            .sortedBy { it.periodNumber }
        val periodByNumber = regularPeriods.associateBy { it.periodNumber!! }
        val courseById = snapshot.courses.associateBy { it.id }
        val currentWeek = status.currentWeek ?: 1
        val selected = (selectedWeek ?: currentWeek).coerceIn(1, semester.totalWeeks)

        val week = TodayScheduleCalculator.buildWeekView(
            semester = semester,
            currentWeek = currentWeek,
            selectedWeek = selected,
            now = now,
            periodByNumber = periodByNumber,
            regularPeriods = regularPeriods,
            slots = snapshot.slots,
            courseById = courseById,
            ongoingIds = emptySet(),
            nextId = null,
        )

        val hasAnyItem = snapshot.courses.isNotEmpty()
        val showGuide = !guideDismissed && !hasAnyItem

        return ScheduleUiState(
            isLoading = false,
            phase = TodayScreenPhase.ACTIVE,
            profileName = profile.name,
            totalWeeks = semester.totalWeeks,
            currentWeek = currentWeek,
            isManualOverride = status.isManualOverride,
            week = week,
            showGuide = showGuide,
            hasAnyItem = hasAnyItem,
            editorDraft = editor,
            confirmDeleteCourseId = confirmDelete,
            message = message,
        )
    }

    private fun validateDraft(draft: ScheduleEditorDraft): String? {
        if (draft.name.isBlank()) return "请输入名称"
        if (draft.dayOfWeek !in 1..7) return "请选择星期"
        if (draft.startPeriod < 1 || draft.endPeriod < 1) return "节次范围不合法"
        val maxPeriod = currentSnapshot().current?.periods?.maxOfOrNull { it.periodNumber ?: 0 } ?: 24
        if (draft.startPeriod > maxPeriod || draft.endPeriod > maxPeriod) return "节次超出当前作息方案"
        if (draft.endPeriod < draft.startPeriod) return "结束节次不能早于开始节次"
        when (draft.weekType) {
            WeekType.ALL, WeekType.ODD, WeekType.EVEN -> {
                if (draft.startWeek !in 1..30 || draft.endWeek !in 1..30) return "起止周需在 1–30"
                if (draft.endWeek < draft.startWeek) return "结束周不能早于开始周"
            }

            WeekType.CUSTOM -> {
                val weeks = parseWeeks(draft.customWeeksText)
                if (weeks.isEmpty()) return "自定义周次需为逗号分隔的 1–30 周次"
            }
        }
        return null
    }

    private fun parseWeeks(value: String): List<Int> =
        value.split(Regex("[,，;；、\\s]+"))
            .filter { it.isNotBlank() }
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..30 }
            .distinct()
            .sorted()

    private companion object {
        const val REFRESH_INTERVAL_MS = 20_000L
    }
}
