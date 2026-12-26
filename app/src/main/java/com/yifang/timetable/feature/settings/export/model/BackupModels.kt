package com.yifang.timetable.feature.settings.export.model

import com.yifang.timetable.data.model.DuplicateResolution
import kotlinx.serialization.Serializable

const val BACKUP_SCHEMA_VERSION = 1
const val BACKUP_MIME_TYPE = "application/json"

@Serializable
data class TimetableBackup(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION,
    val exportedAt: String,
    val semesters: List<BackupSemester> = emptyList(),
    val scheduleProfiles: List<BackupScheduleProfile> = emptyList(),
    val schedulePeriods: List<BackupSchedulePeriod> = emptyList(),
    val courses: List<BackupCourse> = emptyList(),
    val timeSlots: List<BackupTimeSlot> = emptyList(),
    val reminderTasks: List<BackupReminderTask> = emptyList(),
    val courseReminders: List<BackupCourseReminder> = emptyList(),
    val homeworkNotes: List<BackupHomeworkNote>? = null,
)

@Serializable
data class BackupHomeworkNote(
    val id: Long = 0,
    val courseName: String,
    val noteDateEpochDay: Long,
    val content: String? = null,
    val remindAtEpochMillis: Long? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

@Serializable
data class BackupSemester(
    val id: Long,
    val name: String,
    val startDateEpochDay: Long,
    val totalWeeks: Int,
    val isActive: Boolean,
    val manualCurrentWeek: Int? = null,
    val isArchived: Boolean = false,
    val archivedAtEpochDay: Long? = null,
)

@Serializable
data class BackupScheduleProfile(
    val id: Long,
    val semesterId: Long,
    val name: String,
    val effectiveFromEpochDay: Long? = null,
    val effectiveToEpochDay: Long? = null,
    val defaultClassMinutes: Int,
    val breakMinutes: Int,
    val totalPeriods: Int,
    val isActive: Boolean,
)

@Serializable
data class BackupSchedulePeriod(
    val id: Long,
    val profileId: Long,
    val periodKey: String,
    val category: String,
    val periodNumber: Int? = null,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val isOverridden: Boolean,
)

@Serializable
data class BackupCourse(
    val id: Long,
    val profileId: Long,
    val name: String,
    val teacher: String? = null,
    val location: String? = null,
    val colorHex: String,
    val isCustom: Boolean = false,
)

@Serializable
data class BackupTimeSlot(
    val id: Long,
    val courseId: Long,
    val dayOfWeek: Int,
    val startPeriod: Int,
    val endPeriod: Int,
    val startWeek: Int,
    val endWeek: Int,
    val weekType: String,
    val customWeeks: String = "",
)

@Serializable
data class BackupReminderTask(
    val id: Long,
    val title: String,
    val targetWeek: Int,
    val targetWeekday: Int,
    val offsetDays: Int,
    val remindTime: String,
    val enabled: Boolean,
    val courseId: Long? = null,
)

@Serializable
data class BackupCourseReminder(
    val id: Long,
    val courseId: Long,
    val offsetMinutes: Int,
    val enabled: Boolean,
)

data class BackupCounts(
    val semesters: Int,
    val scheduleProfiles: Int,
    val schedulePeriods: Int,
    val courses: Int,
    val timeSlots: Int,
    val reminderTasks: Int,
    val courseReminders: Int,
    val homeworkNotes: Int = 0,
) {
    val reminderRules: Int get() = reminderTasks + courseReminders
}

data class BackupDuplicateInfo(
    val existingCourseId: Long,
    val existingName: String,
    val existingTeacher: String?,
    val existingLocation: String?,
)

data class BackupCoursePreview(
    val backupCourseId: Long,
    val name: String,
    val teacher: String?,
    val location: String?,
    val semesterName: String,
    val profileName: String,
    val slotsSummary: String,
    val duplicate: BackupDuplicateInfo? = null,
    val resolution: DuplicateResolution = DuplicateResolution.SKIP,
)

data class BackupImportPreview(
    val sourceName: String,
    val exportedAt: String,
    val counts: BackupCounts,
    val courses: List<BackupCoursePreview>,
) {
    val duplicateCount: Int get() = courses.count { it.duplicate != null }
    val selectedCourseCount: Int get() = courses.count { it.duplicate == null || it.resolution != DuplicateResolution.SKIP }
}

data class BackupImportDraft(
    val backup: TimetableBackup,
    val preview: BackupImportPreview,
)

data class BackupExportResult(
    val uri: String,
    val fileName: String,
    val byteCount: Int,
    val exportedAt: String,
)

data class BackupImportResult(
    val coursesAdded: Int,
    val coursesOverwritten: Int,
    val coursesSkipped: Int,
    val semestersProcessed: Int,
    val profilesProcessed: Int,
    val reminderTasksAdded: Int,
    val courseRemindersSaved: Int,
)

class BackupValidationException(message: String) : Exception(message)