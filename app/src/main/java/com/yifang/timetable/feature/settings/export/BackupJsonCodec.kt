package com.yifang.timetable.feature.settings.export

import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleTimeCalculator
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.feature.settings.export.model.BACKUP_SCHEMA_VERSION
import com.yifang.timetable.feature.settings.export.model.BackupValidationException
import com.yifang.timetable.feature.settings.export.model.TimetableBackup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

object BackupJsonCodec {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = true
    }

    private val remindTimeRegex = Regex("""^([01]?\d|2[0-3]):([0-5]\d)$""")
    private val colorHexRegex = Regex("""^#[0-9A-Fa-f]{6}$""")

    fun encode(backup: TimetableBackup): String = json.encodeToString(TimetableBackup.serializer(), backup)

    fun decodeAndValidate(raw: String): TimetableBackup {
        val text = raw.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) {
            throw BackupValidationException("JSON 文件内容为空")
        }

        val element = try {
            json.parseToJsonElement(text)
        } catch (error: Exception) {
            throw BackupValidationException("不是有效的 JSON 文件：${error.message ?: "解析失败"}")
        }
        val obj = element as? JsonObject
            ?: throw BackupValidationException("JSON 顶层必须是对象")

        val schemaElement = obj["schemaVersion"]
            ?: throw BackupValidationException("字段校验失败：缺少 schemaVersion")
        val schemaPrimitive = schemaElement as? JsonPrimitive
        val schemaVersion = schemaPrimitive
            ?.takeUnless { it.isString }
            ?.intOrNull
            ?: throw BackupValidationException("字段校验失败：schemaVersion 必须是整数")
        if (schemaVersion != BACKUP_SCHEMA_VERSION) {
            throw BackupValidationException(
                "不支持的备份版本：schemaVersion=$schemaVersion，当前仅支持 $BACKUP_SCHEMA_VERSION",
            )
        }

        val topLevelErrors = mutableListOf<String>()
        val exportedAt = obj["exportedAt"] as? JsonPrimitive
        if (exportedAt == null || exportedAt.isString.not() || exportedAt.contentOrNull.isNullOrBlank()) {
            topLevelErrors += "exportedAt 必须是非空字符串"
        }
        REQUIRED_TABLES.forEach { key ->
            when (val value = obj[key]) {
                null -> topLevelErrors += "缺少字段 $key"
                !is JsonArray -> topLevelErrors += "字段 $key 必须是数组"
                else -> Unit
            }
        }
        if (topLevelErrors.isNotEmpty()) {
            throw BackupValidationException(formatErrors(topLevelErrors))
        }

        val backup = try {
            json.decodeFromString(TimetableBackup.serializer(), text)
        } catch (error: Exception) {
            val reason = error.message?.lineSequence()?.firstOrNull()?.trim()
            throw BackupValidationException("备份字段格式错误：${reason ?: "无法解析"}")
        }

        val errors = validateBackup(backup)
        if (errors.isNotEmpty()) {
            throw BackupValidationException(formatErrors(errors))
        }
        return backup
    }

    internal fun validateBackup(backup: TimetableBackup): List<String> {
        val errors = mutableListOf<String>()
        val semesterIds = mutableSetOf<Long>()
        val profileIds = mutableSetOf<Long>()
        val courseIds = mutableSetOf<Long>()
        val slotIds = mutableSetOf<Long>()
        val periodIds = mutableSetOf<Long>()
        val taskIds = mutableSetOf<Long>()
        val courseReminderIds = mutableSetOf<Long>()
        val periodKeysByProfile = mutableSetOf<Pair<Long, String>>()

        backup.semesters.forEachIndexed { index, row ->
            val at = "semesters[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!semesterIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.name.isBlank()) errors += "$at.name 不能为空"
            if (row.startDateEpochDay < 0) errors += "$at.startDateEpochDay 不能为负数"
            if (row.totalWeeks !in 1..30) errors += "$at.totalWeeks 需在 1..30"
            if (row.manualCurrentWeek != null && row.manualCurrentWeek !in 1..row.totalWeeks) {
                errors += "$at.manualCurrentWeek 需在 1..${row.totalWeeks}"
            }
        }

        backup.scheduleProfiles.forEachIndexed { index, row ->
            val at = "scheduleProfiles[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!profileIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.semesterId !in semesterIds) errors += "$at.semesterId 引用了不存在的学期：${row.semesterId}"
            if (row.name.isBlank()) errors += "$at.name 不能为空"
            if (row.defaultClassMinutes !in ScheduleTimeCalculator.MIN_CLASS_MINUTES..ScheduleTimeCalculator.MAX_CLASS_MINUTES) {
                errors += "$at.defaultClassMinutes 需在 ${ScheduleTimeCalculator.MIN_CLASS_MINUTES}..${ScheduleTimeCalculator.MAX_CLASS_MINUTES}"
            }
            if (row.breakMinutes !in ScheduleTimeCalculator.MIN_BREAK_MINUTES..ScheduleTimeCalculator.MAX_BREAK_MINUTES) {
                errors += "$at.breakMinutes 需在 ${ScheduleTimeCalculator.MIN_BREAK_MINUTES}..${ScheduleTimeCalculator.MAX_BREAK_MINUTES}"
            }
            if (row.totalPeriods !in ScheduleTimeCalculator.MIN_PERIODS..ScheduleTimeCalculator.MAX_PERIODS) {
                errors += "$at.totalPeriods 需在 ${ScheduleTimeCalculator.MIN_PERIODS}..${ScheduleTimeCalculator.MAX_PERIODS}"
            }
            if (row.effectiveFromEpochDay != null && row.effectiveToEpochDay != null &&
                row.effectiveToEpochDay < row.effectiveFromEpochDay
            ) {
                errors += "$at.effectiveToEpochDay 不能早于 effectiveFromEpochDay"
            }
        }

        backup.scheduleProfiles.forEachIndexed { index, profile ->
            if (backup.schedulePeriods.none { it.profileId == profile.id }) {
                errors += "scheduleProfiles[$index] 缺少对应的 schedulePeriods"
            }
        }

        backup.schedulePeriods.forEachIndexed { index, row ->
            val at = "schedulePeriods[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!periodIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.profileId !in profileIds) errors += "$at.profileId 引用了不存在的作息方案：${row.profileId}"
            if (row.periodKey.isBlank()) errors += "$at.periodKey 不能为空"
            if (!periodKeysByProfile.add(row.profileId to row.periodKey)) {
                errors += "$at.periodKey 在方案 ${row.profileId} 中重复：${row.periodKey}"
            }
            if (SchedulePeriodCategory.entries.none { it.name == row.category }) {
                errors += "$at.category 不是有效分类：${row.category}"
            }
            if (row.periodNumber != null && row.periodNumber !in 1..24) {
                errors += "$at.periodNumber 需在 1..24"
            }
            if (row.startMinuteOfDay !in 0..2880 || row.endMinuteOfDay !in 0..2880) {
                errors += "$at 起止时间需在 0..2880 分钟"
            }
            if (row.endMinuteOfDay <= row.startMinuteOfDay) {
                errors += "$at.endMinuteOfDay 必须晚于 startMinuteOfDay"
            }
        }

        backup.courses.forEachIndexed { index, row ->
            val at = "courses[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!courseIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.profileId !in profileIds) errors += "$at.profileId 引用了不存在的作息方案：${row.profileId}"
            if (row.name.isBlank()) errors += "$at.name 不能为空"
            if (row.colorHex.isBlank() || !colorHexRegex.matches(row.colorHex)) {
                errors += "$at.colorHex 需为 #RRGGBB 格式"
            }
        }

        backup.timeSlots.forEachIndexed { index, row ->
            val at = "timeSlots[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!slotIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.courseId !in courseIds) errors += "$at.courseId 引用了不存在的课程：${row.courseId}"
            if (row.dayOfWeek !in 1..7) errors += "$at.dayOfWeek 需在 1..7"
            if (row.startPeriod !in 1..24 || row.endPeriod !in 1..24) errors += "$at 节次需在 1..24"
            if (row.endPeriod < row.startPeriod) errors += "$at.endPeriod 不能早于 startPeriod"
            val weekType = WeekType.entries.firstOrNull { it.name == row.weekType }
            if (weekType == null) {
                errors += "$at.weekType 不是有效周次类型：${row.weekType}"
            } else if (weekType == WeekType.CUSTOM) {
                if (parseBackupCustomWeeks(row.customWeeks).isNullOrEmpty()) {
                    errors += "$at.customWeeks 需为逗号分隔的 1..30 周次"
                }
            } else {
                if (row.startWeek !in 1..30 || row.endWeek !in 1..30) errors += "$at 起止周需在 1..30"
                if (row.endWeek < row.startWeek) errors += "$at.endWeek 不能早于 startWeek"
            }
        }

        backup.reminderTasks.forEachIndexed { index, row ->
            val at = "reminderTasks[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!taskIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.title.isBlank()) errors += "$at.title 不能为空"
            if (row.targetWeek !in 1..30) errors += "$at.targetWeek 需在 1..30"
            if (row.targetWeekday !in 1..7) errors += "$at.targetWeekday 需在 1..7"
            if (row.offsetDays !in 0..30) errors += "$at.offsetDays 需在 0..30"
            if (remindTimeRegex.matchEntire(row.remindTime) == null) errors += "$at.remindTime 需为 HH:mm"
            if (row.courseId != null && row.courseId !in courseIds) {
                errors += "$at.courseId 引用了不存在的课程：${row.courseId}"
            }
        }

        val reminderCourseIds = mutableSetOf<Long>()
        backup.courseReminders.forEachIndexed { index, row ->
            val at = "courseReminders[$index]"
            if (row.id <= 0) errors += "$at.id 必须大于 0" else if (!courseReminderIds.add(row.id)) errors += "$at.id 重复：${row.id}"
            if (row.courseId !in courseIds) errors += "$at.courseId 引用了不存在的课程：${row.courseId}"
            if (!reminderCourseIds.add(row.courseId)) errors += "$at.courseId 在 course_reminders 中重复：${row.courseId}"
            if (row.offsetMinutes !in 0..1440) errors += "$at.offsetMinutes 需在 0..1440"
        }
        return errors
    }

    private fun formatErrors(errors: List<String>): String {
        val shown = errors.take(MAX_ERRORS).joinToString("\n") { "• $it" }
        val rest = if (errors.size > MAX_ERRORS) "\n• 其余 ${errors.size - MAX_ERRORS} 项未列出" else ""
        return "字段校验失败：\n$shown$rest"
    }

    private val REQUIRED_TABLES = listOf(
        "semesters",
        "scheduleProfiles",
        "schedulePeriods",
        "courses",
        "timeSlots",
        "reminderTasks",
        "courseReminders",
    )
    private const val MAX_ERRORS = 8
}

internal fun parseBackupCustomWeeks(value: String): List<Int>? {
    val tokens = value
        .replace("第", "")
        .replace("周", "")
        .split(Regex("[,，;；、\\s]+"))
        .filter { it.isNotBlank() }
    if (tokens.isEmpty()) return null
    val weeks = mutableListOf<Int>()
    tokens.forEach { token ->
        val number = token.toIntOrNull() ?: return null
        if (number !in 1..30) return null
        weeks += number
    }
    return weeks.distinct().sorted()
}