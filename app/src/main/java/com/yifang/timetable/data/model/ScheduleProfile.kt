package com.yifang.timetable.data.model

data class ScheduleProfile(
    val id: Long = 0,
    val semesterId: Long,
    val name: String,
    val effectiveFromEpochDay: Long? = null,
    val effectiveToEpochDay: Long? = null,
    val defaultClassMinutes: Int = DEFAULT_CLASS_MINUTES,
    val breakMinutes: Int = DEFAULT_BREAK_MINUTES,
    val totalPeriods: Int = DEFAULT_TOTAL_PERIODS,
    val isActive: Boolean = false,
) {
    val effectiveRangeText: String
        get() = when {
            effectiveFromEpochDay == null && effectiveToEpochDay == null -> "不限生效日期"
            effectiveFromEpochDay == null -> "至 ${EpochDayUtils.formatIsoDate(effectiveToEpochDay!!)}"
            effectiveToEpochDay == null -> "${EpochDayUtils.formatIsoDate(effectiveFromEpochDay)} 起"
            else -> "${EpochDayUtils.formatIsoDate(effectiveFromEpochDay)} ~ ${EpochDayUtils.formatIsoDate(effectiveToEpochDay)}"
        }

    val durationSummary: String
        get() = "单节 $defaultClassMinutes 分钟 · 课间 $breakMinutes 分钟 · $totalPeriods 节"
}

data class ScheduleProfileWithPeriods(
    val profile: ScheduleProfile,
    val periods: List<SchedulePeriod>,
)