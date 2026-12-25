package com.yifang.timetable.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WeekPatternTest {
    @Test
    fun customWeeks_areFilteredDeduplicatedAndSorted() {
        val pattern = NormalizedWeekPattern.from(
            weekType = WeekType.CUSTOM,
            startWeek = 9,
            endWeek = 2,
            customWeeks = listOf(5, 1, 3, 3, 0, 31),
        )

        assertEquals("CUSTOM:1,3,5", pattern.canonical())
        assertEquals(listOf(1, 3, 5), pattern.customWeeks)
        assertEquals(1, pattern.startWeek)
        assertEquals(5, pattern.endWeek)
    }

    @Test
    fun nonCustomWeekType_usesRangeAndIgnoresCustomList() {
        val pattern = NormalizedWeekPattern.from(
            weekType = WeekType.ALL,
            startWeek = 1,
            endWeek = 16,
            customWeeks = listOf(3, 5),
        )

        assertEquals("ALL:1-16", pattern.canonical())
        assertEquals(emptyList<Int>(), pattern.customWeeks)
    }

    @Test
    fun duplicateKey_normalizesNameAndCustomWeekOrder() {
        val first = course(
            name = "  高等数学 ",
            weekType = WeekType.CUSTOM,
            customWeeks = listOf(5, 1, 3),
        ).toDuplicateKey(profileId = 1)
        val second = course(
            name = "高等数学",
            weekType = WeekType.CUSTOM,
            customWeeks = listOf(1, 3, 5, 3),
        ).toDuplicateKey(profileId = 1)
        val odd = course(
            name = "高等数学",
            weekType = WeekType.ODD,
            startWeek = 1,
            endWeek = 5,
        ).toDuplicateKey(profileId = 1)

        assertEquals(first, second)
        assertEquals("CUSTOM:1,3,5", first.customWeeks)
        assertNotEquals(first, odd)
    }

    private fun course(
        name: String,
        weekType: WeekType,
        startWeek: Int = 0,
        endWeek: Int = 0,
        customWeeks: List<Int> = emptyList(),
    ) = ImportedCourse(
        id = "test",
        name = name,
        teacher = "张老师",
        location = "A-101",
        dayOfWeek = 1,
        startPeriod = 1,
        endPeriod = 2,
        startWeek = startWeek,
        endWeek = endWeek,
        weekType = weekType,
        customWeeks = customWeeks,
        confidence = 1f,
        colorHex = "#4F6BED",
    )
}