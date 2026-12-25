package com.yifang.timetable.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.CurrentScheduleResolver
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import com.yifang.timetable.feature.today.model.CourseDetail
import com.yifang.timetable.feature.today.model.NowSnapshot
import com.yifang.timetable.feature.today.model.TodayEvent
import com.yifang.timetable.feature.today.model.TodayScheduleCalculator
import com.yifang.timetable.feature.today.model.TodayTab
import com.yifang.timetable.feature.today.model.TodayUiState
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private data class ResolvedToday(
    val semester: Semester,
    val current: ScheduleProfileWithPeriods?,
    val matchedByDate: Boolean,
)

private data class TodayDataSnapshot(
    val semester: Semester?,
    val current: ScheduleProfileWithPeriods?,
    val matchedByDate: Boolean,
    val courses: List<Course>,
    val slots: List<TimeSlot>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
    private val currentScheduleResolver: CurrentScheduleResolver,
) : ViewModel() {
    private val nowFlow = MutableStateFlow(NowSnapshot.now())
    private val selectedTabFlow = MutableStateFlow(TodayTab.TODAY)
    private val selectedWeekOverrideFlow = MutableStateFlow<Int?>(null)
    private val selectedDetailFlow = MutableStateFlow<CourseDetail?>(null)

    private val timetableFlow: Flow<TodayDataSnapshot> = combine(
        semesterRepository.observeActive(),
        nowFlow.map { it.epochDay }.distinctUntilChanged(),
    ) { semester, todayEpochDay ->
        semester to todayEpochDay
    }.flatMapLatest { (semester, todayEpochDay) ->
        if (semester == null) {
            flowOf(
                TodayDataSnapshot(
                    semester = null,
                    current = null,
                    matchedByDate = false,
                    courses = emptyList(),
                    slots = emptyList(),
                ),
            )
        } else {
            scheduleProfileRepository.observeBySemesterWithPeriods(semester.id)
                .map { profiles ->
                    val resolved = currentScheduleResolver.resolve(
                        profiles = profiles.map { it.profile },
                        todayEpochDay = todayEpochDay,
                    )
                    val current = resolved?.let { resolution ->
                        profiles.firstOrNull { it.profile.id == resolution.profile.id }
                    }
                    ResolvedToday(
                        semester = semester,
                        current = current,
                        matchedByDate = resolved?.matchedByDate ?: false,
                    )
                }
                .flatMapLatest { resolved ->
                    val profileId = resolved.current?.profile?.id
                    if (profileId == null) {
                        flowOf(
                            TodayDataSnapshot(
                                semester = resolved.semester,
                                current = null,
                                matchedByDate = false,
                                courses = emptyList(),
                                slots = emptyList(),
                            ),
                        )
                    } else {
                        combine(
                            courseRepository.observeByProfile(profileId),
                            timeSlotRepository.observeByProfile(profileId),
                        ) { courses, slots ->
                            TodayDataSnapshot(
                                semester = resolved.semester,
                                current = resolved.current,
                                matchedByDate = resolved.matchedByDate,
                                courses = courses,
                                slots = slots,
                            )
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        timetableFlow,
        nowFlow,
        selectedTabFlow,
        selectedWeekOverrideFlow,
        selectedDetailFlow,
    ) { data, now, selectedTab, selectedWeek, selectedDetail ->
        TodayScheduleCalculator.calculate(
            semester = data.semester,
            current = data.current,
            matchedByDate = data.matchedByDate,
            courses = data.courses,
            slots = data.slots,
            now = now,
            selectedWeek = selectedWeek,
            selectedTab = selectedTab,
        ).copy(selectedDetail = selectedDetail)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(REFRESH_INTERVAL_MS)
                refreshNow()
            }
        }
    }

    fun onEvent(event: TodayEvent) {
        when (event) {
            is TodayEvent.SelectTab -> {
                selectedTabFlow.value = event.tab
            }

            TodayEvent.PreviousWeek -> {
                val weekView = uiState.value.weekView
                if (weekView.canGoPrevious) {
                    selectedWeekOverrideFlow.value = weekView.weekNumber - 1
                }
            }

            TodayEvent.NextWeek -> {
                val weekView = uiState.value.weekView
                if (weekView.canGoNext) {
                    selectedWeekOverrideFlow.value = weekView.weekNumber + 1
                }
            }

            TodayEvent.BackToCurrentWeek -> {
                selectedWeekOverrideFlow.value = null
            }

            is TodayEvent.CourseClicked -> {
                selectedDetailFlow.value = event.detail
            }

            TodayEvent.DismissDetail -> {
                selectedDetailFlow.value = null
            }

            TodayEvent.RefreshNow -> refreshNow()
        }
    }

    private fun refreshNow() {
        nowFlow.value = NowSnapshot.now()
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 20_000L
    }
}