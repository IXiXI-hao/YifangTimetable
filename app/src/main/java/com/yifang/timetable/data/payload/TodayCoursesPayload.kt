package com.yifang.timetable.data.payload

import org.json.JSONArray
import org.json.JSONObject

/**
 * 今日课程对外数据（DataStore / Wear OS Data Layer 共用）。
 *
 * - date：ISO 日期 yyyy-MM-dd
 * - weekday：1=周一 ... 7=周日（与项目内 dayOfWeek 一致）
 * - currentWeek：当前教学周；无学期、未开学或学期已结束时为 null
 * - periodIndex：课程起始节次（1-based）
 */
data class TodayCoursesPayload(
    val date: String,
    val weekday: Int,
    val currentWeek: Int?,
    val courses: List<TodayCoursePayload>,
)

data class TodayCoursePayload(
    val name: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val periodIndex: Int,
)

object TodayCoursesJsonCodec {
    fun encode(payload: TodayCoursesPayload): String {
        val root = JSONObject()
        root.put("date", payload.date)
        root.put("weekday", payload.weekday)
        root.put("currentWeek", payload.currentWeek ?: JSONObject.NULL)
        val courseArray = JSONArray()
        payload.courses.forEach { course ->
            val item = JSONObject()
            item.put("name", course.name)
            item.put("startTime", course.startTime)
            item.put("endTime", course.endTime)
            item.put("room", course.room)
            item.put("periodIndex", course.periodIndex)
            courseArray.put(item)
        }
        root.put("courses", courseArray)
        return root.toString()
    }
}