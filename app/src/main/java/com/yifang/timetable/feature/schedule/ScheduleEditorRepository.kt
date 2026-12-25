package com.yifang.timetable.feature.schedule

import androidx.room.withTransaction
import com.yifang.timetable.data.local.AppDatabase
import com.yifang.timetable.data.local.CourseEntity
import com.yifang.timetable.data.local.TimeSlotEntity
import com.yifang.timetable.data.model.NormalizedWeekPattern
import com.yifang.timetable.feature.schedule.model.EditorItemType
import com.yifang.timetable.feature.schedule.model.ScheduleEditorDraft
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 课表页直接写库入口：新增 / 更新 / 删除课程或日程，与导入预览写库相互独立。
 * 所有写操作包在单个事务内；保存 / 删除后由调用方触发 reminderScheduler.rescheduleAll()。
 */
@Singleton
class ScheduleEditorRepository @Inject constructor(
    private val database: AppDatabase,
) {
    private val courseDao get() = database.courseDao()
    private val timeSlotDao get() = database.timeSlotDao()
    private val courseReminderDao get() = database.courseReminderDao()

    suspend fun add(draft: ScheduleEditorDraft, profileId: Long): Long = database.withTransaction {
        val isEvent = draft.isEvent
        val colorHex = if (isEvent) ScheduleEditorDraft.EVENT_COLOR_HEX else draft.colorHex
        val courseId = courseDao.upsert(
            CourseEntity(
                id = 0,
                profileId = profileId,
                name = draft.name.trim(),
                teacher = if (isEvent) null else draft.teacher.trim().takeIf { it.isNotBlank() },
                location = draft.location.trim().takeIf { it.isNotBlank() },
                colorHex = colorHex,
                isCustom = isEvent,
            ),
        )
        upsertSlot(courseId = courseId, slotId = 0, draft = draft)
        courseId
    }

    suspend fun update(draft: ScheduleEditorDraft, profileId: Long) = database.withTransaction {
        val courseId = draft.editingCourseId ?: return@withTransaction
        val existing = courseDao.getById(courseId) ?: return@withTransaction
        val wasEvent = existing.isCustom
        val isEvent = draft.isEvent

        if (wasEvent && !isEvent) {
            // 日程改回课程：不自动补建课前提醒规则，保留既有状态。
        }
        if (!wasEvent && isEvent) {
            // 课程改为日程：移除它的课前提醒规则。
            courseReminderDao.deleteByCourseId(courseId)
        }

        courseDao.update(
            existing.copy(
                name = draft.name.trim(),
                teacher = if (isEvent) null else draft.teacher.trim().takeIf { it.isNotBlank() },
                location = draft.location.trim().takeIf { it.isNotBlank() },
                colorHex = if (isEvent) ScheduleEditorDraft.EVENT_COLOR_HEX else draft.colorHex,
                isCustom = isEvent,
            ),
        )
        // 仅更新已存在的时间段；editingSlotId 缺失时回退到该课程的首条 slot，绝不插入重复新行。
        val slotId = draft.editingSlotId ?: timeSlotDao.getFirstByCourse(courseId)?.id
        if (slotId != null) {
            upsertSlot(courseId = courseId, slotId = slotId, draft = draft)
        }
    }

    suspend fun delete(courseId: Long) = database.withTransaction {
        // 外键级联删除 time_slots 与 course_reminders；作业提醒 courseId 按 SET NULL 解绑。
        courseDao.deleteById(courseId)
    }

    private suspend fun upsertSlot(courseId: Long, slotId: Long, draft: ScheduleEditorDraft) {
        val pattern = NormalizedWeekPattern.from(
            weekType = draft.weekType,
            startWeek = draft.startWeek,
            endWeek = draft.endWeek,
            customWeeks = parseCustomWeeks(draft.customWeeksText),
        )
        timeSlotDao.upsert(
            TimeSlotEntity(
                id = slotId,
                courseId = courseId,
                dayOfWeek = draft.dayOfWeek,
                startPeriod = draft.startPeriod,
                endPeriod = draft.endPeriod,
                startWeek = pattern.startWeek,
                endWeek = pattern.endWeek,
                weekType = pattern.weekType.name,
                customWeeks = pattern.customWeeksText,
            ),
        )
    }

    private fun parseCustomWeeks(value: String): List<Int> =
        value.split(Regex("[,，;；、\\s]+"))
            .filter { it.isNotBlank() }
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..30 }
            .distinct()
            .sorted()
}
