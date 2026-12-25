package com.yifang.timetable.data.model

const val DEFAULT_CLASS_MINUTES = 45
const val DEFAULT_BREAK_MINUTES = 10
const val DEFAULT_TOTAL_PERIODS = 12

object ScheduleTimeCalculator {
    const val FIRST_PERIOD_START_MINUTE = 8 * 60
    const val MIN_PERIODS = 1
    const val MAX_PERIODS = 24
    const val MIN_CLASS_MINUTES = 1
    const val MAX_CLASS_MINUTES = 240
    const val MIN_BREAK_MINUTES = 0
    const val MAX_BREAK_MINUTES = 120

    private data class SpecialPeriodDefault(
        val category: SchedulePeriodCategory,
        val key: String,
        val startMinuteOfDay: Int,
        val endMinuteOfDay: Int,
    )

    private val specialDefaults = listOf(
        SpecialPeriodDefault(
            category = SchedulePeriodCategory.MORNING_READING,
            key = SchedulePeriodCategory.MORNING_READING.name,
            startMinuteOfDay = 7 * 60 + 20,
            endMinuteOfDay = 7 * 60 + 50,
        ),
        SpecialPeriodDefault(
            category = SchedulePeriodCategory.EVENING_READING,
            key = SchedulePeriodCategory.EVENING_READING.name,
            startMinuteOfDay = 18 * 60 + 30,
            endMinuteOfDay = 19 * 60,
        ),
        SpecialPeriodDefault(
            category = SchedulePeriodCategory.EVENING_STUDY,
            key = SchedulePeriodCategory.EVENING_STUDY.name,
            startMinuteOfDay = 19 * 60 + 10,
            endMinuteOfDay = 21 * 60,
        ),
    )

    /**
     * 按默认时长重算全部未覆盖节次；早读/晚读/晚自习单独归类，仅在未覆盖时使用内置默认时间。
     *
     * 常规课从 08:00 开始：start(n) = 08:00 + (n - 1) * (单节时长 + 课间时长)。
     * 已覆盖的节次保留手动起止时间不变。
     */
    fun buildPeriods(
        profileId: Long,
        classMinutes: Int,
        breakMinutes: Int,
        totalPeriods: Int,
        existing: List<SchedulePeriod> = emptyList(),
    ): List<SchedulePeriod> {
        val safeClass = classMinutes.coerceIn(MIN_CLASS_MINUTES, MAX_CLASS_MINUTES)
        val safeBreak = breakMinutes.coerceIn(MIN_BREAK_MINUTES, MAX_BREAK_MINUTES)
        val safeTotal = totalPeriods.coerceIn(MIN_PERIODS, MAX_PERIODS)
        val existingByKey = existing.associateBy { it.periodKey }

        val specials = specialDefaults.map { default ->
            val old = existingByKey[default.key]
            if (old != null && old.isOverridden) {
                old.copy(
                    profileId = profileId,
                    category = default.category,
                    periodNumber = null,
                )
            } else {
                SchedulePeriod(
                    id = old?.id ?: 0L,
                    profileId = profileId,
                    periodKey = default.key,
                    category = default.category,
                    periodNumber = null,
                    startMinuteOfDay = default.startMinuteOfDay,
                    endMinuteOfDay = default.endMinuteOfDay,
                    isOverridden = false,
                )
            }
        }

        val regular = (1..safeTotal).map { number ->
            val key = number.toString()
            val old = existingByKey[key]
            if (old != null && old.isOverridden) {
                old.copy(
                    profileId = profileId,
                    periodKey = key,
                    category = SchedulePeriodCategory.REGULAR,
                    periodNumber = number,
                )
            } else {
                val startMinute = FIRST_PERIOD_START_MINUTE + (number - 1) * (safeClass + safeBreak)
                SchedulePeriod(
                    id = old?.id ?: 0L,
                    profileId = profileId,
                    periodKey = key,
                    category = SchedulePeriodCategory.REGULAR,
                    periodNumber = number,
                    startMinuteOfDay = startMinute,
                    endMinuteOfDay = startMinute + safeClass,
                    isOverridden = false,
                )
            }
        }

        return specials + regular
    }

    fun applyOverride(
        periods: List<SchedulePeriod>,
        periodKey: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
    ): List<SchedulePeriod> = periods.map { period ->
        if (period.periodKey == periodKey) {
            period.copy(
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                isOverridden = true,
            )
        } else {
            period
        }
    }

    fun resetToDefault(
        profileId: Long,
        classMinutes: Int,
        breakMinutes: Int,
        totalPeriods: Int,
        existing: List<SchedulePeriod>,
        periodKey: String,
    ): List<SchedulePeriod> {
        val cleared = existing.map { period ->
            if (period.periodKey == periodKey) period.copy(isOverridden = false) else period
        }
        return buildPeriods(
            profileId = profileId,
            classMinutes = classMinutes,
            breakMinutes = breakMinutes,
            totalPeriods = totalPeriods,
            existing = cleared,
        )
    }

    fun sortedForDisplay(periods: List<SchedulePeriod>): List<SchedulePeriod> =
        periods.sortedWith(
            compareBy<SchedulePeriod> { categoryOrder(it.category) }
                .thenBy { it.periodNumber ?: 0 },
        )

    private fun categoryOrder(category: SchedulePeriodCategory): Int = when (category) {
        SchedulePeriodCategory.MORNING_READING -> 0
        SchedulePeriodCategory.REGULAR -> 1
        SchedulePeriodCategory.EVENING_READING -> 2
        SchedulePeriodCategory.EVENING_STUDY -> 3
    }
}