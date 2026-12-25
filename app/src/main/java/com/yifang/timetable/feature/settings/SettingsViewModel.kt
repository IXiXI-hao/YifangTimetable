package com.yifang.timetable.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.CurrentScheduleResolver
import com.yifang.timetable.data.model.DEFAULT_BREAK_MINUTES
import com.yifang.timetable.data.model.DEFAULT_CLASS_MINUTES
import com.yifang.timetable.data.model.DEFAULT_TOTAL_PERIODS
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.ScheduleProfile
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.ScheduleTimeCalculator
import com.yifang.timetable.data.model.ScheduleTimeFormatter
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.SemesterCalculator
import com.yifang.timetable.data.preferences.LaunchTabPreferences
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.feature.settings.model.PeriodOverrideDialogState
import com.yifang.timetable.feature.settings.model.ProfileDraft
import com.yifang.timetable.feature.settings.model.SettingsEvent
import com.yifang.timetable.feature.settings.model.SettingsTab
import com.yifang.timetable.feature.settings.model.SettingsUiState
import com.yifang.timetable.feature.settings.model.toDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val currentScheduleResolver: CurrentScheduleResolver,
    private val launchTabPreferences: LaunchTabPreferences,
) : ViewModel() {
    private var todayEpochDay: Long = EpochDayUtils.todayEpochDay()
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            todayEpochDay = todayEpochDay,
            todayText = EpochDayUtils.formatIsoDate(todayEpochDay),
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        viewModelScope.launch {
            launchTabPreferences.launchTab.collect { tab ->
                _uiState.update { it.copy(launchTab = tab) }
            }
        }
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SelectTab -> _uiState.update {
                it.copy(selectedTab = event.tab, message = null)
            }

            is SettingsEvent.SelectProfile -> selectProfile(event.profileId)
            SettingsEvent.NewProfileClicked -> createNewProfileDraft()
            SettingsEvent.DeleteProfileClicked -> deleteSelectedProfile()
            is SettingsEvent.ProfileNameChanged -> updateDraft {
                it.copy(name = event.value)
            }

            is SettingsEvent.EffectiveFromChanged -> updateDraft {
                it.copy(effectiveFrom = event.value)
            }

            is SettingsEvent.EffectiveToChanged -> updateDraft {
                it.copy(effectiveTo = event.value)
            }

            is SettingsEvent.DefaultClassMinutesChanged -> onDefaultClassMinutesChanged(event.value)
            is SettingsEvent.BreakMinutesChanged -> onBreakMinutesChanged(event.value)
            is SettingsEvent.TotalPeriodsChanged -> onTotalPeriodsChanged(event.value)
            is SettingsEvent.ActiveToggled -> updateDraft {
                it.copy(isActive = event.enabled)
            }

            is SettingsEvent.SetProfileActive -> setProfileActive(event.profileId, event.enabled)

            SettingsEvent.SaveProfileClicked -> saveProfile()
            is SettingsEvent.PeriodEditClicked -> openPeriodDialog(event.periodKey)
            is SettingsEvent.PeriodStartChanged -> updatePeriodDialog {
                it.copy(startText = event.value, error = null)
            }

            is SettingsEvent.PeriodEndChanged -> updatePeriodDialog {
                it.copy(endText = event.value, error = null)
            }

            SettingsEvent.PeriodSaveClicked -> savePeriodOverride()
            SettingsEvent.PeriodResetClicked -> resetPeriodOverride()
            SettingsEvent.PeriodDialogDismissed -> _uiState.update {
                it.copy(periodDialog = null)
            }

            is SettingsEvent.SemesterStartDateChanged -> updateSemesterDraft {
                it.copy(startDateText = event.value)
            }

            is SettingsEvent.SemesterTotalWeeksChanged -> updateSemesterDraft {
                it.copy(totalWeeksText = event.value)
            }

            is SettingsEvent.ManualWeekToggleChanged -> onManualToggleChanged(event.enabled)
            is SettingsEvent.ManualWeekChanged -> updateSemesterDraft {
                it.copy(manualCurrentWeekText = event.value)
            }

            SettingsEvent.SaveSemesterClicked -> saveSemester()
            SettingsEvent.MessageDismissed -> _uiState.update { it.copy(message = null) }
            is SettingsEvent.SelectLaunchTab -> viewModelScope.launch {
                launchTabPreferences.set(event.tab)
                _uiState.update { it.copy(launchTab = event.tab) }
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            semesterRepository.observeActive().collectLatest { semester ->
                todayEpochDay = EpochDayUtils.todayEpochDay()
                val status = semester?.let { SemesterCalculator.status(it, todayEpochDay) }
                _uiState.update { state ->
                    val draft = state.semesterDraft
                    val nextDraft = when {
                        semester == null -> null
                        draft == null || draft.id != semester.id -> semester.toDraft()
                        else -> draft
                    }
                    state.copy(
                        isLoading = false,
                        todayEpochDay = todayEpochDay,
                        todayText = EpochDayUtils.formatIsoDate(todayEpochDay),
                        activeSemesterId = semester?.id,
                        semesterStatus = status,
                        semesterDraft = nextDraft,
                    )
                }

                if (semester == null) {
                    _uiState.update {
                        it.copy(
                            profiles = emptyList(),
                            currentProfileId = null,
                            currentMatchedByDate = false,
                            profileDraft = null,
                            selectedProfileId = null,
                        )
                    }
                    return@collectLatest
                }

                scheduleProfileRepository.observeBySemesterWithPeriods(semester.id)
                    .collectLatest { profilesWithPeriods ->
                        val resolved = currentScheduleResolver.resolve(
                            profiles = profilesWithPeriods.map { it.profile },
                            todayEpochDay = todayEpochDay,
                        )
                        _uiState.update { state ->
                            val draft = state.profileDraft
                            val needInitialDraft = draft == null ||
                                draft.semesterId != semester.id ||
                                (draft.id != null && profilesWithPeriods.none { it.profile.id == draft.id })
                            val nextDraft = if (needInitialDraft) {
                                initialDraft(profilesWithPeriods, resolved?.profile?.id)
                            } else {
                                draft
                            }
                            state.copy(
                                isLoading = false,
                                profiles = profilesWithPeriods,
                                currentProfileId = resolved?.profile?.id,
                                currentMatchedByDate = resolved?.matchedByDate ?: false,
                                profileDraft = nextDraft,
                                selectedProfileId = nextDraft?.id,
                            )
                        }
                    }
            }
        }
    }

    private fun initialDraft(
        profiles: List<ScheduleProfileWithPeriods>,
        preferredProfileId: Long?,
    ): ProfileDraft? {
        val target = profiles.firstOrNull { it.profile.id == preferredProfileId }
            ?: profiles.firstOrNull()
            ?: return null
        return target.profile.toDraft(
            ScheduleTimeCalculator.sortedForDisplay(target.periods),
        )
    }

    private fun selectProfile(profileId: Long) {
        val target = _uiState.value.profiles.firstOrNull { it.profile.id == profileId } ?: return
        _uiState.update { state ->
            state.copy(
                profileDraft = target.profile.toDraft(
                    ScheduleTimeCalculator.sortedForDisplay(target.periods),
                ),
                selectedProfileId = target.profile.id,
                profileError = null,
                periodDialog = null,
                message = null,
            )
        }
    }

    private fun setProfileActive(profileId: Long, enabled: Boolean) {
        val snapshot = _uiState.value
        val target = snapshot.profiles.firstOrNull { it.profile.id == profileId } ?: return
        viewModelScope.launch {
            try {
                scheduleProfileRepository.setActive(profileId, enabled)
                _uiState.update { state ->
                    val updatedProfiles = state.profiles.map { item ->
                        val shouldBeActive = when {
                            item.profile.id == profileId -> enabled
                            enabled && item.profile.semesterId == target.profile.semesterId -> false
                            else -> item.profile.isActive
                        }
                        if (item.profile.isActive == shouldBeActive) {
                            item
                        } else {
                            item.copy(profile = item.profile.copy(isActive = shouldBeActive))
                        }
                    }
                    val nextDraft = state.profileDraft?.let { draft ->
                        when {
                            draft.id == profileId -> draft.copy(isActive = enabled)
                            enabled && draft.semesterId == target.profile.semesterId -> draft.copy(isActive = false)
                            else -> draft
                        }
                    }
                    state.copy(
                        profiles = updatedProfiles,
                        profileDraft = nextDraft,
                        message = if (enabled) {
                            "已将「${target.profile.name}」设为备用方案，今日课程与提醒已更新"
                        } else {
                            "已取消「${target.profile.name}」的备用方案设置"
                        },
                        profileError = null,
                        periodDialog = null,
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(profileError = "切换失败：${error.message ?: "请重试"}")
                }
            }
        }
    }

    private fun createNewProfileDraft() {
        val state = _uiState.value
        val semesterId = state.activeSemesterId
        if (semesterId == null) {
            _uiState.update { it.copy(profileError = "当前没有激活的学期") }
            return
        }
        val periods = ScheduleTimeCalculator.buildPeriods(
            profileId = 0L,
            classMinutes = DEFAULT_CLASS_MINUTES,
            breakMinutes = DEFAULT_BREAK_MINUTES,
            totalPeriods = DEFAULT_TOTAL_PERIODS,
        )
        val name = "新作息方案 ${state.profiles.size + 1}"
        _uiState.update { current ->
            current.copy(
                profileDraft = ProfileDraft(
                    id = null,
                    semesterId = semesterId,
                    name = name,
                    effectiveFrom = "",
                    effectiveTo = "",
                    defaultClassMinutes = DEFAULT_CLASS_MINUTES.toString(),
                    breakMinutes = DEFAULT_BREAK_MINUTES.toString(),
                    totalPeriods = DEFAULT_TOTAL_PERIODS.toString(),
                    isActive = false,
                    periods = periods,
                ),
                selectedProfileId = null,
                profileError = null,
                periodDialog = null,
                message = null,
            )
        }
    }

    private fun deleteSelectedProfile() {
        val state = _uiState.value
        val draft = state.profileDraft ?: return
        val profileId = draft.id
        if (profileId == null) {
            val fallback = initialDraft(state.profiles, state.currentProfileId)
            _uiState.update {
                it.copy(
                    profileDraft = fallback,
                    selectedProfileId = fallback?.id,
                    profileError = null,
                    message = "已放弃未保存的新方案",
                )
            }
            return
        }
        if (state.profiles.size <= 1) {
            _uiState.update { it.copy(profileError = "至少保留一套作息方案") }
            return
        }
        viewModelScope.launch {
            try {
                scheduleProfileRepository.deleteById(profileId)
                _uiState.update {
                    it.copy(
                        selectedProfileId = null,
                        profileError = null,
                        periodDialog = null,
                        message = "已删除作息方案",
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(profileError = "删除失败：${error.message ?: "未知错误"}")
                }
            }
        }
    }

    private fun onDefaultClassMinutesChanged(value: String) {
        _uiState.update { state ->
            val draft = state.profileDraft ?: return@update state
            val classMinutes = value.trim().toIntOrNull()
            val nextDraft = if (classMinutes != null && classMinutes in ScheduleTimeCalculator.MIN_CLASS_MINUTES..ScheduleTimeCalculator.MAX_CLASS_MINUTES) {
                recalculateDraft(
                    draft = draft.copy(defaultClassMinutes = value),
                    classMinutes = classMinutes,
                )
            } else {
                draft.copy(defaultClassMinutes = value)
            }
            state.copy(profileDraft = nextDraft, profileError = null)
        }
    }

    private fun onBreakMinutesChanged(value: String) {
        _uiState.update { state ->
            val draft = state.profileDraft ?: return@update state
            val breakMinutes = value.trim().toIntOrNull()
            val nextDraft = if (breakMinutes != null && breakMinutes in ScheduleTimeCalculator.MIN_BREAK_MINUTES..ScheduleTimeCalculator.MAX_BREAK_MINUTES) {
                recalculateDraft(
                    draft = draft.copy(breakMinutes = value),
                    breakMinutes = breakMinutes,
                )
            } else {
                draft.copy(breakMinutes = value)
            }
            state.copy(profileDraft = nextDraft, profileError = null)
        }
    }

    private fun onTotalPeriodsChanged(value: String) {
        _uiState.update { state ->
            val draft = state.profileDraft ?: return@update state
            val totalPeriods = value.trim().toIntOrNull()
            val nextDraft = if (totalPeriods != null && totalPeriods in ScheduleTimeCalculator.MIN_PERIODS..ScheduleTimeCalculator.MAX_PERIODS) {
                recalculateDraft(
                    draft = draft.copy(totalPeriods = value),
                    totalPeriods = totalPeriods,
                )
            } else {
                draft.copy(totalPeriods = value)
            }
            state.copy(profileDraft = nextDraft, profileError = null)
        }
    }

    private fun recalculateDraft(
        draft: ProfileDraft,
        classMinutes: Int = draft.defaultClassMinutes.trim().toIntOrNull() ?: DEFAULT_CLASS_MINUTES,
        breakMinutes: Int = draft.breakMinutes.trim().toIntOrNull() ?: DEFAULT_BREAK_MINUTES,
        totalPeriods: Int = draft.totalPeriods.trim().toIntOrNull() ?: DEFAULT_TOTAL_PERIODS,
    ): ProfileDraft = draft.copy(
        periods = ScheduleTimeCalculator.sortedForDisplay(
            ScheduleTimeCalculator.buildPeriods(
                profileId = draft.id ?: 0L,
                classMinutes = classMinutes,
                breakMinutes = breakMinutes,
                totalPeriods = totalPeriods,
                existing = draft.periods,
            ),
        ),
    )

    private fun saveProfile() {
        val state = _uiState.value
        val draft = state.profileDraft ?: return
        if (state.isSaving) return

        val name = draft.name.trim()
        val classMinutes = draft.defaultClassMinutes.trim().toIntOrNull()
        val breakMinutes = draft.breakMinutes.trim().toIntOrNull()
        val totalPeriods = draft.totalPeriods.trim().toIntOrNull()
        val fromText = draft.effectiveFrom.trim()
        val toText = draft.effectiveTo.trim()
        val fromEpochDay = if (fromText.isEmpty()) null else EpochDayUtils.parseIsoDate(fromText)
        val toEpochDay = if (toText.isEmpty()) null else EpochDayUtils.parseIsoDate(toText)

        val error = when {
            name.isEmpty() -> "请输入作息方案名称"
            classMinutes == null || classMinutes !in ScheduleTimeCalculator.MIN_CLASS_MINUTES..ScheduleTimeCalculator.MAX_CLASS_MINUTES ->
                "单节时长需填写 ${ScheduleTimeCalculator.MIN_CLASS_MINUTES}-${ScheduleTimeCalculator.MAX_CLASS_MINUTES} 的整数"
            breakMinutes == null || breakMinutes !in ScheduleTimeCalculator.MIN_BREAK_MINUTES..ScheduleTimeCalculator.MAX_BREAK_MINUTES ->
                "课间时长需填写 ${ScheduleTimeCalculator.MIN_BREAK_MINUTES}-${ScheduleTimeCalculator.MAX_BREAK_MINUTES} 的整数"
            totalPeriods == null || totalPeriods !in ScheduleTimeCalculator.MIN_PERIODS..ScheduleTimeCalculator.MAX_PERIODS ->
                "节数需填写 ${ScheduleTimeCalculator.MIN_PERIODS}-${ScheduleTimeCalculator.MAX_PERIODS} 的整数"
            fromText.isNotEmpty() && fromEpochDay == null -> "生效开始日期格式应为 YYYY-MM-DD"
            toText.isNotEmpty() && toEpochDay == null -> "生效结束日期格式应为 YYYY-MM-DD"
            fromEpochDay != null && toEpochDay != null && toEpochDay < fromEpochDay ->
                "生效结束日期不能早于开始日期"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(profileError = error, message = null) }
            return
        }

        val normalizedPeriods = ScheduleTimeCalculator.sortedForDisplay(
            ScheduleTimeCalculator.buildPeriods(
                profileId = draft.id ?: 0L,
                classMinutes = classMinutes!!,
                breakMinutes = breakMinutes!!,
                totalPeriods = totalPeriods!!,
                existing = draft.periods,
            ),
        )
        val profile = ScheduleProfile(
            id = draft.id ?: 0L,
            semesterId = draft.semesterId,
            name = name,
            effectiveFromEpochDay = fromEpochDay,
            effectiveToEpochDay = toEpochDay,
            defaultClassMinutes = classMinutes,
            breakMinutes = breakMinutes,
            totalPeriods = totalPeriods,
            isActive = draft.isActive,
        )

        _uiState.update { it.copy(isSaving = true, profileError = null, message = null) }
        viewModelScope.launch {
            try {
                val savedId = scheduleProfileRepository.saveProfileWithPeriods(profile, normalizedPeriods)
                val savedDraft = draft.copy(
                    id = savedId,
                    name = name,
                    effectiveFrom = fromEpochDay?.let(EpochDayUtils::formatIsoDate).orEmpty(),
                    effectiveTo = toEpochDay?.let(EpochDayUtils::formatIsoDate).orEmpty(),
                    defaultClassMinutes = classMinutes.toString(),
                    breakMinutes = breakMinutes.toString(),
                    totalPeriods = totalPeriods.toString(),
                    periods = normalizedPeriods.map { it.copy(profileId = savedId) },
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        profileDraft = savedDraft,
                        selectedProfileId = savedId,
                        periodDialog = null,
                        profileError = null,
                        message = "作息方案已保存，今日课程与提醒已更新",
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        profileError = "保存失败：${error.message ?: "未知错误"}",
                    )
                }
            }
        }
    }

    private fun openPeriodDialog(periodKey: String) {
        val period = _uiState.value.profileDraft
            ?.periods
            ?.firstOrNull { it.periodKey == periodKey }
            ?: return
        _uiState.update {
            it.copy(
                periodDialog = PeriodOverrideDialogState(
                    periodKey = period.periodKey,
                    label = period.label,
                    startText = ScheduleTimeFormatter.format(period.startMinuteOfDay),
                    endText = ScheduleTimeFormatter.format(period.endMinuteOfDay),
                    isOverridden = period.isOverridden,
                    error = null,
                ),
            )
        }
    }

    private fun updatePeriodDialog(transform: (PeriodOverrideDialogState) -> PeriodOverrideDialogState) {
        _uiState.update { state ->
            val dialog = state.periodDialog ?: return@update state
            state.copy(periodDialog = transform(dialog))
        }
    }

    private fun savePeriodOverride() {
        val state = _uiState.value
        val draft = state.profileDraft ?: return
        val dialog = state.periodDialog ?: return
        val startMinute = ScheduleTimeFormatter.parse(dialog.startText)
        val endMinute = ScheduleTimeFormatter.parse(dialog.endText)
        val error = when {
            startMinute == null || endMinute == null ->
                "时间格式应为 HH:mm，跨日可写为「次日 HH:mm」"
            endMinute <= startMinute ->
                "结束时间必须晚于开始时间"
            else -> null
        }
        if (error != null) {
            _uiState.update {
                it.copy(periodDialog = dialog.copy(error = error))
            }
            return
        }
        val updatedPeriods = ScheduleTimeCalculator.sortedForDisplay(
            ScheduleTimeCalculator.applyOverride(
                periods = draft.periods,
                periodKey = dialog.periodKey,
                startMinuteOfDay = startMinute!!,
                endMinuteOfDay = endMinute!!,
            ),
        )
        _uiState.update {
            it.copy(
                profileDraft = draft.copy(periods = updatedPeriods),
                periodDialog = null,
                profileError = null,
                message = "已更新单节时间，保存方案后生效",
            )
        }
    }

    private fun resetPeriodOverride() {
        val state = _uiState.value
        val draft = state.profileDraft ?: return
        val dialog = state.periodDialog ?: return
        val classMinutes = draft.defaultClassMinutes.trim().toIntOrNull() ?: DEFAULT_CLASS_MINUTES
        val breakMinutes = draft.breakMinutes.trim().toIntOrNull() ?: DEFAULT_BREAK_MINUTES
        val totalPeriods = draft.totalPeriods.trim().toIntOrNull() ?: DEFAULT_TOTAL_PERIODS
        val resetPeriods = ScheduleTimeCalculator.sortedForDisplay(
            ScheduleTimeCalculator.resetToDefault(
                profileId = draft.id ?: 0L,
                classMinutes = classMinutes,
                breakMinutes = breakMinutes,
                totalPeriods = totalPeriods,
                existing = draft.periods,
                periodKey = dialog.periodKey,
            ),
        )
        _uiState.update {
            it.copy(
                profileDraft = draft.copy(periods = resetPeriods),
                periodDialog = null,
                profileError = null,
                message = "已恢复默认时间，保存方案后生效",
            )
        }
    }

    private fun onManualToggleChanged(enabled: Boolean) {
        _uiState.update { state ->
            val draft = state.semesterDraft ?: return@update state
            val totalWeeks = draft.totalWeeksText.trim().toIntOrNull()
                ?: return@update state
            val nextText = if (enabled && !draft.manualOverrideEnabled) {
                val autoWeek = state.semesterStatus?.autoWeek
                if (autoWeek != null && autoWeek in 1..totalWeeks) {
                    autoWeek.toString()
                } else {
                    "1"
                }
            } else {
                draft.manualCurrentWeekText
            }
            state.copy(
                semesterDraft = draft.copy(
                    manualOverrideEnabled = enabled,
                    manualCurrentWeekText = nextText,
                ),
                semesterError = null,
            )
        }
    }

    private fun updateDraft(transform: (ProfileDraft) -> ProfileDraft) {
        _uiState.update { state ->
            val draft = state.profileDraft ?: return@update state
            state.copy(profileDraft = transform(draft), profileError = null, message = null)
        }
    }

    private fun updateSemesterDraft(transform: (com.yifang.timetable.feature.settings.model.SemesterDraft) -> com.yifang.timetable.feature.settings.model.SemesterDraft) {
        _uiState.update { state ->
            val draft = state.semesterDraft ?: return@update state
            state.copy(semesterDraft = transform(draft), semesterError = null, message = null)
        }
    }

    private fun saveSemester() {
        val state = _uiState.value
        val draft = state.semesterDraft ?: return
        if (state.isSaving) return

        val startEpochDay = EpochDayUtils.parseIsoDate(draft.startDateText)
        val totalWeeks = draft.totalWeeksText.trim().toIntOrNull()
        val manualWeek = if (draft.manualOverrideEnabled) {
            draft.manualCurrentWeekText.trim().toIntOrNull()
        } else {
            null
        }
        val error = when {
            startEpochDay == null -> "开学日期格式应为 YYYY-MM-DD"
            totalWeeks == null || totalWeeks !in 1..30 -> "总周数需填写 1-30 的整数"
            draft.manualOverrideEnabled && manualWeek == null -> "手动当前周次需填写整数"
            draft.manualOverrideEnabled && !SemesterCalculator.isValidManualWeek(manualWeek, totalWeeks!!) ->
                "手动当前周次需在 1-$totalWeeks 之间"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(semesterError = error, message = null) }
            return
        }

        _uiState.update { it.copy(isSaving = true, semesterError = null, message = null) }
        viewModelScope.launch {
            try {
                val existing: Semester? = semesterRepository.getById(draft.id)
                if (existing == null) {
                    _uiState.update {
                        it.copy(isSaving = false, semesterError = "当前学期不存在，请返回重试")
                    }
                    return@launch
                }
                val updated = existing.copy(
                    startDateEpochDay = startEpochDay!!,
                    totalWeeks = totalWeeks!!,
                    manualCurrentWeek = manualWeek,
                )
                semesterRepository.save(updated)
                val normalizedStart = EpochDayUtils.formatIsoDate(startEpochDay)
                _uiState.update { current ->
                    val currentDraft = current.semesterDraft
                    current.copy(
                        isSaving = false,
                        semesterDraft = currentDraft?.copy(
                            startDateText = normalizedStart,
                            totalWeeksText = totalWeeks.toString(),
                            manualOverrideEnabled = manualWeek != null,
                            manualCurrentWeekText = manualWeek?.toString().orEmpty(),
                        ),
                        semesterError = null,
                        message = "学期设置已保存，今日课程与提醒已更新",
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        semesterError = "保存失败：${error.message ?: "未知错误"}",
                    )
                }
            }
        }
    }
}