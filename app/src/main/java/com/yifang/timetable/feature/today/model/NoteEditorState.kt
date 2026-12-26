package com.yifang.timetable.feature.today.model

enum class RemindOption(val label: String) {
    NONE("不提醒"),
    MIN_10("10 分钟后"),
    MIN_30("30 分钟后"),
    HOUR_1("1 小时后"),
    TONIGHT_20("今晚 20:00"),
    CUSTOM("自定义"),
}

data class NoteEditorState(
    val noteId: Long?,
    val courseId: Long?,
    val courseName: String,
    val periodText: String,
    val timeRangeText: String,
    val noteDateEpochDay: Long,
    val draftText: String = "",
    val keptImages: List<String> = emptyList(),
    val addedImages: List<String> = emptyList(),
    val removedImages: List<String> = emptyList(),
    val remindOption: RemindOption = RemindOption.NONE,
    val customTimeText: String = "",
    val remindAtMillis: Long? = null,
    val error: String? = null,
) {
    val allImages: List<String> get() = keptImages + addedImages
}
