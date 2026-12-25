package com.yifang.timetable.data.model

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class SemesterPhase {
    NOT_STARTED,
    IN_PROGRESS,
    FINISHED,
}

enum class WeekParity(val label: String) {
    ODD("单周"),
    EVEN("双周"),
}

data class SemesterStatus(
    val phase: SemesterPhase,
    val startDateEpochDay: Long,
    val todayEpochDay: Long,
    val totalWeeks: Int,
    val autoWeek: Int,
    val currentWeek: Int?,
    val isManualOverride: Boolean,
    val parity: WeekParity?,
) {
    val statusLabel: String
        get() = when (phase) {
            SemesterPhase.NOT_STARTED -> "未开学"
            SemesterPhase.FINISHED -> "学期已结束"
            SemesterPhase.IN_PROGRESS -> "第 ${currentWeek ?: "-"} 周 · ${parity?.label ?: "-"}"
        }

    val detailText: String
        get() = when (phase) {
            SemesterPhase.NOT_STARTED -> {
                val days = (startDateEpochDay - todayEpochDay).coerceAtLeast(0L)
                "开学日期 ${EpochDayUtils.formatIsoDate(startDateEpochDay)}，距离开学还有 $days 天"
            }

            SemesterPhase.FINISHED -> {
                "开学日期 ${EpochDayUtils.formatIsoDate(startDateEpochDay)}，共 $totalWeeks 周，当前已超出总周数"
            }

            SemesterPhase.IN_PROGRESS -> {
                val source = if (isManualOverride) "手动覆盖" else "自动计算"
                "开学日期 ${EpochDayUtils.formatIsoDate(startDateEpochDay)}，共 $totalWeeks 周（$source）"
            }
        }

    val boundaryNote: String?
        get() = when {
            !isManualOverride -> null
            todayEpochDay < startDateEpochDay ->
                "当前日期早于开学日期，已按手动周次显示"
            autoWeek > totalWeeks ->
                "当前日期已超出总周数，已按手动周次显示"
            else -> null
        }
}

object SemesterCalculator {
    fun status(semester: Semester, todayEpochDay: Long): SemesterStatus {
        val autoWeek = EpochDayUtils.floorDiv(
            todayEpochDay - semester.startDateEpochDay,
            DAYS_PER_WEEK,
        ).toInt() + 1
        val manualWeek = semester.manualCurrentWeek?.takeIf { it in 1..semester.totalWeeks }

        val phase: SemesterPhase
        val currentWeek: Int?
        val isManual: Boolean
        if (manualWeek != null) {
            phase = SemesterPhase.IN_PROGRESS
            currentWeek = manualWeek
            isManual = true
        } else if (todayEpochDay < semester.startDateEpochDay) {
            phase = SemesterPhase.NOT_STARTED
            currentWeek = null
            isManual = false
        } else if (autoWeek > semester.totalWeeks) {
            phase = SemesterPhase.FINISHED
            currentWeek = null
            isManual = false
        } else {
            phase = SemesterPhase.IN_PROGRESS
            currentWeek = autoWeek
            isManual = false
        }

        val parity = currentWeek?.let { week ->
            if (week % 2 == 1) WeekParity.ODD else WeekParity.EVEN
        }
        return SemesterStatus(
            phase = phase,
            startDateEpochDay = semester.startDateEpochDay,
            todayEpochDay = todayEpochDay,
            totalWeeks = semester.totalWeeks,
            autoWeek = autoWeek,
            currentWeek = currentWeek,
            isManualOverride = isManual,
            parity = parity,
        )
    }

    fun isValidManualWeek(week: Int?, totalWeeks: Int): Boolean =
        week != null && totalWeeks >= 1 && week in 1..totalWeeks

    private const val DAYS_PER_WEEK = 7L
}

object EpochDayUtils {
    private val isoDateRegex = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")

    fun todayEpochDay(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
        }
        return toEpochDay(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun toEpochDay(year: Int, month: Int, dayOfMonth: Int): Long {
        val calendar = Calendar.getInstance(UTC).apply {
            clear()
            set(year, month - 1, dayOfMonth)
        }
        return floorDiv(calendar.timeInMillis, MILLIS_PER_DAY)
    }

    fun parseIsoDate(text: String): Long? {
        val value = text.trim()
        val match = isoDateRegex.matchEntire(value) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (year !in 1900..2200 || month !in 1..12 || day !in 1..31) return null

        val calendar = Calendar.getInstance(UTC).apply {
            clear()
            isLenient = false
            set(year, month - 1, day)
        }
        return try {
            calendar.timeInMillis
            if (
                calendar.get(Calendar.YEAR) != year ||
                calendar.get(Calendar.MONTH) != month - 1 ||
                calendar.get(Calendar.DAY_OF_MONTH) != day
            ) {
                return null
            }
            floorDiv(calendar.timeInMillis, MILLIS_PER_DAY)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun formatIsoDate(epochDay: Long): String {
        val calendar = Calendar.getInstance(UTC).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return String.format(
            Locale.ROOT,
            "%04d-%02d-%02d",
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun floorDiv(a: Long, b: Long): Long {
        var quotient = a / b
        if ((a xor b) < 0 && quotient * b != a) {
            quotient--
        }
        return quotient
    }

    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    private const val MILLIS_PER_DAY = 86_400_000L
}