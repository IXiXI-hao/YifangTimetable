package com.yifang.timetable.feature.settings.model

import com.yifang.timetable.data.model.DEFAULT_BREAK_MINUTES
import com.yifang.timetable.data.model.DEFAULT_CLASS_MINUTES
import com.yifang.timetable.data.model.DEFAULT_TOTAL_PERIODS
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.ScheduleProfile
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.SemesterStatus

enum class SettingsTab(val title: String) {
    SCHEDULE("作息方案"),
    SEMESTER("学期设置"),
}

data class ProfileDraft(
    val id: Long? = null,
    val semesterId: Long,
    val name: String,
    val effectiveFrom: String = "",
    val effectiveTo: String = "",
    val defaultClassMinutes: String = DEFAULT_CLASS_MINUTES.toString(),
    val breakMinutes: String = DEFAULT_BREAK_MINUTES.toString(),
    val totalPeriods: String = DEFAULT_TOTAL_PERIODS.toString(),
    val isActive: Boolean = false,
    val periods: List<SchedulePeriod> = emptyList(),
) {
    val isNew: Boolean get() = id == null
}

data class PeriodOverrideDialogState(
    val periodKey: String,
    val label: String,
    val startText: String,
    val endText: String,
    val isOverridden: Boolean,
    val error: String? = null,
)

data class SemesterDraft(
    val id: Long,
    val name: String,
    val startDateText: String,
    val totalWeeksText: String,
    val manualOverrideEnabled: Boolean,
    val manualCurrentWeekText: String,
)

data class SettingsUiState(
    val isLoading: Boolean = true,
    val selectedTab: SettingsTab = SettingsTab.SCHEDULE,
    val todayEpochDay: Long = 0L,
    val todayText: String = "",
    val activeSemesterId: Long? = null,
    val launchTab: com.yifang.timetable.data.preferences.LaunchTab =
        com.yifang.timetable.data.preferences.LaunchTab.TODAY,
    val profiles: List<ScheduleProfileWithPeriods> = emptyList(),
    val selectedProfileId: Long? = null,
    val currentProfileId: Long? = null,
    val currentMatchedByDate: Boolean = false,
    val profileDraft: ProfileDraft? = null,
    val profileError: String? = null,
    val periodDialog: PeriodOverrideDialogState? = null,
    val semesterStatus: SemesterStatus? = null,
    val semesterDraft: SemesterDraft? = null,
    val semesterError: String? = null,
    val isSaving: Boolean = false,
    val message: String? = null,
) {
    val currentProfile: ScheduleProfile?
        get() = profiles.firstOrNull { it.profile.id == currentProfileId }?.profile

    val currentProfileWithPeriods: ScheduleProfileWithPeriods?
        get() = profiles.firstOrNull { it.profile.id == currentProfileId }
}

internal fun ScheduleProfile.toDraft(periods: List<SchedulePeriod>): ProfileDraft = ProfileDraft(
    id = id,
    semesterId = semesterId,
    name = name,
    effectiveFrom = effectiveFromEpochDay?.let(EpochDayUtils::formatIsoDate).orEmpty(),
    effectiveTo = effectiveToEpochDay?.let(EpochDayUtils::formatIsoDate).orEmpty(),
    defaultClassMinutes = defaultClassMinutes.toString(),
    breakMinutes = breakMinutes.toString(),
    totalPeriods = totalPeriods.toString(),
    isActive = isActive,
    periods = periods,
)

internal fun Semester.toDraft(): SemesterDraft = SemesterDraft(
    id = id,
    name = name,
    startDateText = EpochDayUtils.formatIsoDate(startDateEpochDay),
    totalWeeksText = totalWeeks.toString(),
    manualOverrideEnabled = manualCurrentWeek != null,
    manualCurrentWeekText = manualCurrentWeek?.toString().orEmpty(),
)