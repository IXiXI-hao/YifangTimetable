package com.yifang.timetable.data.model

import java.util.Locale

enum class SchedulePeriodCategory(val displayName: String) {
    MORNING_READING("早读"),
    REGULAR("常规课"),
    EVENING_READING("晚读"),
    EVENING_STUDY("晚自习"),
}

data class SchedulePeriod(
    val id: Long = 0,
    val profileId: Long,
    val periodKey: String,
    val category: SchedulePeriodCategory,
    val periodNumber: Int? = null,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val isOverridden: Boolean = false,
) {
    val label: String
        get() = if (category == SchedulePeriodCategory.REGULAR && periodNumber != null) {
            "第${periodNumber}节"
        } else {
            category.displayName
        }

    val timeRangeText: String
        get() = "${ScheduleTimeFormatter.format(startMinuteOfDay)} – ${ScheduleTimeFormatter.format(endMinuteOfDay)}"
}

object ScheduleTimeFormatter {
    private val timeRegex = Regex("""^([01]?\d|2[0-3]):([0-5]\d)$""")

    fun format(minuteOfDay: Int): String {
        val dayOffset = Math.floorDiv(minuteOfDay, MINUTES_PER_DAY)
        val minuteInDay = ((minuteOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val base = String.format(Locale.ROOT, "%02d:%02d", minuteInDay / 60, minuteInDay % 60)
        return if (dayOffset > 0) "次日 $base" else base
    }

    /**
     * 支持 `HH:mm` 以及跨日的 `次日 HH:mm`。
     */
    fun parse(text: String): Int? {
        var value = text.trim()
        var dayOffset = 0
        if (value.startsWith("次日")) {
            dayOffset = MINUTES_PER_DAY
            value = value.removePrefix("次日").trim()
        }
        val match = timeRegex.matchEntire(value) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        return dayOffset + hour * 60 + minute
    }

    private const val MINUTES_PER_DAY = 1440
}