package com.yifang.timetable.feature.settings.model

sealed interface SettingsEvent {
    data class SelectTab(val tab: SettingsTab) : SettingsEvent

    data class SelectProfile(val profileId: Long) : SettingsEvent

    data object NewProfileClicked : SettingsEvent

    data object DeleteProfileClicked : SettingsEvent

    data class ProfileNameChanged(val value: String) : SettingsEvent

    data class EffectiveFromChanged(val value: String) : SettingsEvent

    data class EffectiveToChanged(val value: String) : SettingsEvent

    data class DefaultClassMinutesChanged(val value: String) : SettingsEvent

    data class BreakMinutesChanged(val value: String) : SettingsEvent

    data class TotalPeriodsChanged(val value: String) : SettingsEvent

    data class ActiveToggled(val enabled: Boolean) : SettingsEvent

    data class SetProfileActive(val profileId: Long, val enabled: Boolean) : SettingsEvent

    data object SaveProfileClicked : SettingsEvent

    data class PeriodEditClicked(val periodKey: String) : SettingsEvent

    data class PeriodStartChanged(val value: String) : SettingsEvent

    data class PeriodEndChanged(val value: String) : SettingsEvent

    data object PeriodSaveClicked : SettingsEvent

    data object PeriodResetClicked : SettingsEvent

    data object PeriodDialogDismissed : SettingsEvent

    data class SemesterStartDateChanged(val value: String) : SettingsEvent

    data class SemesterTotalWeeksChanged(val value: String) : SettingsEvent

    data class ManualWeekToggleChanged(val enabled: Boolean) : SettingsEvent

    data class ManualWeekChanged(val value: String) : SettingsEvent

    data object SaveSemesterClicked : SettingsEvent

    data object MessageDismissed : SettingsEvent

    data class SelectLaunchTab(val tab: com.yifang.timetable.data.preferences.LaunchTab) : SettingsEvent
}