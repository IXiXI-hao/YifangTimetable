package com.yifang.timetable.data.repository

import com.yifang.timetable.data.model.WeekType
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvTimetableParserTest {
    @Test
    fun decodeBytes_readsUtf8WithBom() {
        val source = "课程名称,教师\n高等数学,张老师"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            source.toByteArray(Charsets.UTF_8)

        assertEquals(source, CsvTimetableParser.decodeBytes(bytes))
    }

    @Test
    fun decodeBytes_fallsBackToGbk() {
        val source = "课程名称,教师,教室\n高等数学,张老师,A-101"
        val bytes = source.toByteArray(Charset.forName("GBK"))

        assertEquals(source, CsvTimetableParser.decodeBytes(bytes))
    }

    @Test
    fun parse_supportsCustomWeeksAndNormalizesOrder() {
        val csv = """
            course,teacher,location,day,start,end,weekType,weeks
            高等数学,张老师,A-101,1,1,2,custom,"5,1,3,3"
        """.trimIndent()

        val preview = CsvTimetableParser.parse(csv, "test.csv")
        val course = preview.courses.single()

        assertEquals("高等数学", course.name)
        assertEquals("张老师", course.teacher)
        assertEquals("A-101", course.location)
        assertEquals(WeekType.CUSTOM, course.weekType)
        assertEquals(listOf(1, 3, 5), course.customWeeks)
        assertEquals(1, course.startWeek)
        assertEquals(5, course.endWeek)
        assertTrue(preview.warnings.isEmpty())
    }

    @Test
    fun parse_marksEmptyLocationAndUnclearWeeksAsWarnings() {
        val csv = """
            课程名称,教师,星期,节次
            体育,李老师,周五,3-4
        """.trimIndent()

        val preview = CsvTimetableParser.parse(csv, "warn.csv")

        assertEquals(1, preview.courses.size)
        assertEquals(2, preview.warnings.size)
        assertTrue(preview.warnings.any { it.type == com.yifang.timetable.data.model.ImportWarningType.MISSING_LOCATION })
        assertTrue(preview.warnings.any { it.type == com.yifang.timetable.data.model.ImportWarningType.UNCLEAR_WEEK_RANGE })
    }
}