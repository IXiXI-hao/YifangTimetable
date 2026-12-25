package com.yifang.timetable.data.model

import java.util.Locale

/**
 * 去重使用的规范化周次模式。
 *
 * - ALL / ODD / EVEN：按「类型:起周-止周」比较，例如 `ALL:1-16`。
 * - CUSTOM：忽略输入顺序并去重，按升序比较，例如 `CUSTOM:1,3,5`。
 */
data class NormalizedWeekPattern(
    val weekType: WeekType,
    val startWeek: Int,
    val endWeek: Int,
    val customWeeks: List<Int>,
) {
    val customWeeksText: String
        get() = customWeeks.joinToString(",")

    fun canonical(): String = when (weekType) {
        WeekType.CUSTOM -> "CUSTOM:$customWeeksText"
        else -> "${weekType.name}:$startWeek-$endWeek"
    }

    companion object {
        fun from(
            weekType: WeekType,
            startWeek: Int,
            endWeek: Int,
            customWeeks: List<Int>,
        ): NormalizedWeekPattern {
            if (weekType != WeekType.CUSTOM) {
                return NormalizedWeekPattern(
                    weekType = weekType,
                    startWeek = startWeek,
                    endWeek = endWeek,
                    customWeeks = emptyList(),
                )
            }
            val normalizedWeeks = customWeeks
                .filter { it in 1..30 }
                .distinct()
                .sorted()
            return NormalizedWeekPattern(
                weekType = WeekType.CUSTOM,
                startWeek = normalizedWeeks.firstOrNull() ?: 0,
                endWeek = normalizedWeeks.lastOrNull() ?: 0,
                customWeeks = normalizedWeeks,
            )
        }
    }
}

data class CourseDuplicateKey(
    val profileId: Long,
    val name: String,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val weekType: String,
    val startWeek: Int,
    val endWeek: Int,
    val customWeeks: String,
    val isCustom: Boolean,
)

fun ImportedCourse.toDuplicateKey(profileId: Long): CourseDuplicateKey {
    val pattern = NormalizedWeekPattern.from(
        weekType = weekType,
        startWeek = startWeek,
        endWeek = endWeek,
        customWeeks = customWeeks,
    )
    return CourseDuplicateKey(
        profileId = profileId,
        name = name.trim().lowercase(Locale.ROOT),
        dayOfWeek = dayOfWeek,
        startPeriod = startPeriod,
        endPeriod = endPeriod,
        weekType = pattern.weekType.name,
        startWeek = pattern.startWeek,
        endWeek = pattern.endWeek,
        customWeeks = pattern.customWeeksText,
        isCustom = false,
    )
}