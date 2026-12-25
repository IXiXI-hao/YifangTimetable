package com.yifang.timetable.feature.settings.semester

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewSemesterUiState(
    val name: String = "",
    val startDateText: String = "",
    val totalWeeksText: String = "20",
    val error: String? = null,
    val isSaving: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class NewSemesterViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val _uiState = MutableStateFlow(NewSemesterUiState())
    val uiState: StateFlow<NewSemesterUiState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(name = suggestName(), startDateText = suggestStartDate()) }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, error = null) }
    }

    fun onStartDateChanged(value: String) {
        _uiState.update { it.copy(startDateText = value, error = null) }
    }

    fun onTotalWeeksChanged(value: String) {
        _uiState.update { it.copy(totalWeeksText = value, error = null) }
    }

    fun create(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        val name = state.name.trim()
        val startEpochDay = EpochDayUtils.parseIsoDate(state.startDateText)
        val totalWeeks = state.totalWeeksText.trim().toIntOrNull()

        val error = when {
            name.isEmpty() -> "请输入学期名称"
            startEpochDay == null -> "请输入正确的开学日期，如 2027-03-01"
            totalWeeks == null || totalWeeks !in 1..30 -> "总周数需填写 1-30 的整数"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            runCatching {
                semesterRepository.createNewSemester(
                    name = name,
                    startDateEpochDay = startEpochDay!!,
                    totalWeeks = totalWeeks!!,
                    todayEpochDay = EpochDayUtils.todayEpochDay(),
                )
                runCatching { reminderScheduler.rescheduleAll() }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, message = "新学期已开始，可导入课表或手动添加。") }
                onSuccess()
            }.onFailure { cause ->
                _uiState.update {
                    it.copy(isSaving = false, error = cause.message ?: "创建失败，请重试")
                }
            }
        }
    }

    private fun suggestName(): String {
        val today = EpochDayUtils.todayEpochDay()
        val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = today * 86_400_000L
        }
        val year = calendar.get(java.util.Calendar.YEAR)
        val month = calendar.get(java.util.Calendar.MONTH) + 1
        return if (month in 8..12) {
            "$year-${year + 1} 春季学期"
        } else {
            "$year-${year + 1} 秋季学期"
        }
    }

    private fun suggestStartDate(): String {
        val today = EpochDayUtils.todayEpochDay()
        val weekday = (((today + 3) % 7 + 7) % 7 + 1).toInt()
        val thisMonday = today - (weekday - 1)
        val nextMonday = thisMonday + 7
        return EpochDayUtils.formatIsoDate(nextMonday)
    }
}
