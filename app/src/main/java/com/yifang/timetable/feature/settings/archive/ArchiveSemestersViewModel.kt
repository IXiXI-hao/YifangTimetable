package com.yifang.timetable.feature.settings.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.SemesterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ArchiveSemestersViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
) : ViewModel() {

    val summaries = semesterRepository.observeArchived().map { semesters ->
        semesters.map { semester ->
            val courseCount = courseRepository.countBySemester(semester.id, isCustom = false)
            val eventCount = courseRepository.countBySemester(semester.id, isCustom = true)
            val endEpochDay = semester.startDateEpochDay + semester.totalWeeks * 7L - 1
            ArchiveSemesterSummary(
                semester = semester,
                courseCount = courseCount,
                eventCount = eventCount,
                startDateText = EpochDayUtils.formatIsoDate(semester.startDateEpochDay),
                endDateText = EpochDayUtils.formatIsoDate(endEpochDay),
                endEpochDay = endEpochDay,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
}
