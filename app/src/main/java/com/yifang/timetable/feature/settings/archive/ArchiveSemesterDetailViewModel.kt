package com.yifang.timetable.feature.settings.archive

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

data class ArchiveDetailUiState(
    val semester: Semester? = null,
    val periods: List<SchedulePeriod> = emptyList(),
    val courses: List<Course> = emptyList(),
    val slots: List<TimeSlot> = emptyList(),
    val noProfile: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArchiveSemesterDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
) : ViewModel() {
    private val semesterId: Long =
        savedStateHandle.get<String>("semesterId")?.toLongOrNull() ?: 0L

    private val _uiState = MutableStateFlow(ArchiveDetailUiState())
    val uiState: MutableStateFlow<ArchiveDetailUiState> = _uiState

    init {
        viewModelScope.launch {
            semesterRepository.observeById(semesterId).filterNotNull().flatMapLatest { semester ->
                scheduleProfileRepository.observeBySemesterWithPeriods(semesterId).flatMapLatest { profileList ->
                    val chosen = profileList.firstOrNull { it.profile.isActive }
                        ?: profileList.firstOrNull()
                    if (chosen == null) {
                        flowOf(ArchiveDetailUiState(semester = semester, noProfile = true))
                    } else {
                        combine(
                            courseRepository.observeByProfile(chosen.profile.id),
                            timeSlotRepository.observeByProfile(chosen.profile.id),
                        ) { courses, slots ->
                            ArchiveDetailUiState(
                                semester = semester,
                                periods = chosen.periods,
                                courses = courses,
                                slots = slots,
                            )
                        }
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ArchiveDetailUiState(),
            ).collect { _uiState.value = it }
        }
    }
}
