package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.ImportPreview
import com.yifang.timetable.data.model.ImportedCourse
import com.yifang.timetable.data.model.NormalizedWeekPattern
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.model.buildImportWarnings
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

object CsvTimetableParser {
    private val rangeRegex = Regex("""(\d{1,2})\s*[-~～至到]\s*(\d{1,2})""")
    private val customSplitRegex = Regex("""[,，;；、\s]+""")
    private val colors = listOf(
        "#4F6BED",
        "#E07A5F",
        "#3D9970",
        "#9B5DE5",
        "#F4A261",
        "#2A9D8F",
    )

    /**
     * 支持 UTF-8（含 BOM）、UTF-16 BOM，以及 GBK/GB18030 回退。
     */
    fun decodeBytes(bytes: ByteArray): String {
        if (bytes.startsWith(0xEF, 0xBB, 0xBF)) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.startsWith(0xFF, 0xFE)) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.startsWith(0xFE, 0xFF)) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            String(bytes, Charset.forName("GBK"))
        }
    }

    fun parse(text: String, sourceName: String): ImportPreview {
        val normalizedText = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val rows = parseRows(normalizedText)
        if (rows.isEmpty()) {
            throw IllegalArgumentException("CSV 文件为空，无法解析")
        }
        val columns = CsvColumns(rows.first())
        val nameIndex = columns.find("course", "coursename", "name", "课程", "课程名称", "课程名")
            ?: throw IllegalArgumentException("CSV 缺少课程名称列（支持 course / name / 课程名称）")
        val teacherIndex = columns.find("teacher", "任课教师", "教师", "老师")
        val locationIndex = columns.find("location", "classroom", "room", "教室", "上课地点", "地点")
        val dayIndex = columns.find("day", "weekday", "dayofweek", "星期", "周几", "星期几")
        val startPeriodIndex = columns.find("startperiod", "start", "开始节", "起始节", "开始节次")
        val endPeriodIndex = columns.find("endperiod", "end", "结束节", "结束节次")
        val periodRangeIndex = columns.find("period", "periods", "节次", "节数")
        val startWeekIndex = columns.find("startweek", "开始周", "起始周")
        val endWeekIndex = columns.find("endweek", "结束周")
        val weekRangeIndex = columns.find("weeks", "weekrange", "周次", "上课周次")
        val weekTypeIndex = columns.find("weektype", "week", "单双周", "周类型", "周次类型")

        val courses = rows.drop(1).mapIndexedNotNull { rowIndex, row ->
            fun cell(index: Int?): String =
                index?.let { row.getOrNull(it)?.trim() }.orEmpty()

            val name = cell(nameIndex)
            if (name.isBlank()) return@mapIndexedNotNull null

            val teacher = cell(teacherIndex).takeIf { it.isNotBlank() }
            val location = cell(locationIndex).takeIf { it.isNotBlank() }
            val dayOfWeek = parseDay(cell(dayIndex)) ?: 1

            val periodRange = parseRange(cell(periodRangeIndex))
            val startPeriod = cell(startPeriodIndex).toIntOrNull() ?: periodRange?.first ?: 1
            val endPeriod = cell(endPeriodIndex).toIntOrNull()
                ?: periodRange?.second
                ?: startPeriod

            val rawWeekType = cell(weekTypeIndex)
            val weekCell = cell(weekRangeIndex)
            var resolvedWeekType = if (rawWeekType.isNotBlank()) {
                parseWeekType(rawWeekType)
            } else {
                detectWeekTypeInText(weekCell) ?: WeekType.ALL
            }

            var startWeek = cell(startWeekIndex).toIntOrNull()
            var endWeek = cell(endWeekIndex).toIntOrNull()
            var customWeeks = emptyList<Int>()

            val range = parseRange(weekCell)
            val customCandidates = parseCustomWeeks(weekCell)
            when {
                resolvedWeekType == WeekType.CUSTOM -> {
                    customWeeks = customCandidates
                    if (startWeek == null) startWeek = customWeeks.minOrNull()
                    if (endWeek == null) endWeek = customWeeks.maxOrNull()
                }

                range != null -> {
                    if (startWeek == null) startWeek = range.first
                    if (endWeek == null) endWeek = range.second
                }

                customCandidates.size >= 2 -> {
                    resolvedWeekType = WeekType.CUSTOM
                    customWeeks = customCandidates
                    if (startWeek == null) startWeek = customWeeks.minOrNull()
                    if (endWeek == null) endWeek = customWeeks.maxOrNull()
                }
            }

            val pattern = NormalizedWeekPattern.from(
                weekType = resolvedWeekType,
                startWeek = startWeek ?: 0,
                endWeek = endWeek ?: 0,
                customWeeks = customWeeks,
            )

            ImportedCourse(
                id = "csv-${rowIndex + 1}",
                name = name,
                teacher = teacher,
                location = location,
                dayOfWeek = dayOfWeek,
                startPeriod = startPeriod,
                endPeriod = endPeriod,
                startWeek = pattern.startWeek,
                endWeek = pattern.endWeek,
                weekType = pattern.weekType,
                confidence = 1f,
                colorHex = colors[rowIndex % colors.size],
                customWeeks = pattern.customWeeks,
            )
        }

        if (courses.isEmpty()) {
            throw IllegalArgumentException("CSV 中没有可导入的课程行")
        }
        return ImportPreview(
            sourceName = sourceName,
            courses = courses,
            warnings = buildImportWarnings(courses),
        )
    }

    private fun parseRows(text: String): List<List<String>> {
        if (text.isBlank()) return emptyList()
        val delimiter = detectDelimiter(text)
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < text.length) {
            val ch = text[index]
            if (inQuotes) {
                if (ch == '"') {
                    if (index + 1 < text.length && text[index + 1] == '"') {
                        field.append('"')
                        index++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> if (field.isEmpty()) inQuotes = true else field.append(ch)
                    delimiter -> {
                        row.add(field.toString().trim())
                        field.clear()
                    }

                    '\n' -> {
                        row.add(field.toString().trim())
                        field.clear()
                        if (row.any { it.isNotBlank() }) rows.add(row)
                        row = mutableListOf()
                    }

                    else -> field.append(ch)
                }
            }
            index++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString().trim())
            if (row.any { it.isNotBlank() }) rows.add(row)
        }
        return rows
    }

    private fun detectDelimiter(text: String): Char {
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val tabCount = firstLine.count { it == '\t' }
        val commaCount = firstLine.count { it == ',' || it == '，' }
        return if (tabCount > commaCount) '\t' else ','
    }

    private fun parseDay(raw: String): Int? {
        val value = raw.trim().lowercase(Locale.ROOT)
        if (value.isEmpty()) return null
        value.toIntOrNull()?.let { if (it in 1..7) return it }
        return when (value) {
            "1", "mon", "monday", "周一", "星期一" -> 1
            "2", "tue", "tuesday", "周二", "星期二" -> 2
            "3", "wed", "wednesday", "周三", "星期三" -> 3
            "4", "thu", "thursday", "周四", "星期四" -> 4
            "5", "fri", "friday", "周五", "星期五" -> 5
            "6", "sat", "saturday", "周六", "星期六" -> 6
            "7", "sun", "sunday", "周日", "周天", "星期日", "星期天" -> 7
            else -> null
        }
    }

    private fun parseWeekType(raw: String): WeekType {
        val value = raw.trim().lowercase(Locale.ROOT).replace(" ", "")
        return when {
            value.contains("custom") || value.contains("自定义") || value.contains("指定周") -> WeekType.CUSTOM
            value.contains("odd") || value.contains("单周") || value == "单" -> WeekType.ODD
            value.contains("even") || value.contains("双周") || value == "双" -> WeekType.EVEN
            else -> WeekType.ALL
        }
    }

    private fun detectWeekTypeInText(raw: String): WeekType? = when {
        raw.contains("单周") -> WeekType.ODD
        raw.contains("双周") -> WeekType.EVEN
        else -> null
    }

    private fun parseRange(raw: String): Pair<Int, Int>? {
        val match = rangeRegex.find(raw) ?: return null
        val start = match.groupValues[1].toIntOrNull() ?: return null
        val end = match.groupValues[2].toIntOrNull() ?: return null
        if (start !in 1..30 || end !in 1..30 || end < start) return null
        return start to end
    }

    private fun parseCustomWeeks(raw: String): List<Int> {
        if (raw.isBlank() || rangeRegex.containsMatchIn(raw)) return emptyList()
        val tokens = raw
            .replace("第", "")
            .replace("周", "")
            .split(customSplitRegex)
            .filter { it.isNotBlank() }
        if (tokens.size < 2) return emptyList()
        val numbers = tokens.mapNotNull { it.toIntOrNull() }
        if (numbers.size != tokens.size) return emptyList()
        return numbers.filter { it in 1..30 }.distinct().sorted()
    }

    private class CsvColumns(headerRow: List<String>) {
        private val indexes: Map<String, Int> = buildMap {
            headerRow.forEachIndexed { index, raw ->
                putIfAbsent(normalizeHeader(raw), index)
            }
        }

        fun find(vararg aliases: String): Int? =
            aliases.firstNotNullOfOrNull { indexes[normalizeHeader(it)] }

        private fun normalizeHeader(raw: String): String =
            raw.removePrefix("\uFEFF")
                .trim()
                .lowercase(Locale.ROOT)
                .replace(" ", "")
                .replace("_", "")
                .replace("-", "")
    }

    private fun ByteArray.startsWith(vararg prefix: Int): Boolean {
        if (size < prefix.size) return false
        return prefix.indices.all { index -> (this[index].toInt() and 0xFF) == prefix[index] }
    }
}