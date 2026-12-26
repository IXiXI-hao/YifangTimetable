package com.yifang.timetable.feature.settings.export

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.yifang.timetable.data.local.AppDatabase
import com.yifang.timetable.data.local.CourseEntity
import com.yifang.timetable.data.local.CourseReminderEntity
import com.yifang.timetable.data.local.ReminderTaskEntity
import com.yifang.timetable.data.local.SchedulePeriodEntity
import com.yifang.timetable.data.local.ScheduleProfileEntity
import com.yifang.timetable.data.local.SemesterEntity
import com.yifang.timetable.data.local.TimeSlotEntity
import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.data.model.HomeworkNote
import com.yifang.timetable.data.model.NormalizedWeekPattern
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.repository.HomeworkNoteRepository
import com.yifang.timetable.feature.settings.export.model.BACKUP_SCHEMA_VERSION
import com.yifang.timetable.feature.settings.export.model.BackupCourse
import com.yifang.timetable.feature.settings.export.model.BackupCoursePreview
import com.yifang.timetable.feature.settings.export.model.BackupCourseReminder
import com.yifang.timetable.feature.settings.export.model.BackupCounts
import com.yifang.timetable.feature.settings.export.model.BackupDuplicateInfo
import com.yifang.timetable.feature.settings.export.model.BackupExportResult
import com.yifang.timetable.feature.settings.export.model.BackupImportDraft
import com.yifang.timetable.feature.settings.export.model.BackupImportPreview
import com.yifang.timetable.feature.settings.export.model.BackupImportResult
import com.yifang.timetable.feature.settings.export.model.BackupHomeworkNote
import com.yifang.timetable.feature.settings.export.model.BackupReminderTask
import com.yifang.timetable.feature.settings.export.model.BackupSchedulePeriod
import com.yifang.timetable.feature.settings.export.model.BackupScheduleProfile
import com.yifang.timetable.feature.settings.export.model.BackupSemester
import com.yifang.timetable.feature.settings.export.model.BackupTimeSlot
import com.yifang.timetable.feature.settings.export.model.BackupValidationException
import com.yifang.timetable.feature.settings.export.model.TimetableBackup
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

interface TimetableBackupRepository {
    suspend fun exportToUri(uri: Uri, fileName: String): BackupExportResult

    suspend fun prepareImport(uri: Uri): BackupImportDraft

    suspend fun importBackup(
        backup: TimetableBackup,
        resolutions: Map<Long, DuplicateResolution>,
    ): BackupImportResult

    fun suggestFileName(nowMillis: Long = System.currentTimeMillis()): String
}

@Singleton
class OfflineTimetableBackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val homeworkNoteRepository: HomeworkNoteRepository,
) : TimetableBackupRepository {

    private val contentResolver get() = context.contentResolver
    private val semesterDao get() = database.semesterDao()
    private val profileDao get() = database.scheduleProfileDao()
    private val periodDao get() = database.schedulePeriodDao()
    private val courseDao get() = database.courseDao()
    private val timeSlotDao get() = database.timeSlotDao()
    private val reminderTaskDao get() = database.reminderTaskDao()
    private val courseReminderDao get() = database.courseReminderDao()

    override fun suggestFileName(nowMillis: Long): String =
        "yifang_timetable_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).format(Date(nowMillis))}.json"

    override suspend fun exportToUri(uri: Uri, fileName: String): BackupExportResult {
        val now = System.currentTimeMillis()
        val backup = buildBackup(now)
        val json = BackupJsonCodec.encode(backup)
        val bytes = json.toByteArray(Charsets.UTF_8)
        try {
            val output = runCatching { contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: contentResolver.openOutputStream(uri)
                ?: throw IOException("无法打开导出文件")
            output.use { stream -> stream.write(bytes) }
        } catch (error: Exception) {
            throw BackupValidationException("导出失败：${error.message ?: "无法写入所选位置"}")
        }
        return BackupExportResult(
            uri = uri.toString(),
            fileName = fileName,
            byteCount = bytes.size,
            exportedAt = backup.exportedAt,
        )
    }

    override suspend fun prepareImport(uri: Uri): BackupImportDraft {
        val text = readBackupText(uri)
        val backup = BackupJsonCodec.decodeAndValidate(text)
        val preview = buildPreview(
            sourceName = queryDisplayName(uri),
            backup = backup,
        )
        return BackupImportDraft(backup = backup, preview = preview)
    }

    override suspend fun importBackup(
        backup: TimetableBackup,
        resolutions: Map<Long, DuplicateResolution>,
    ): BackupImportResult = database.withTransaction {
        val semesterIdMap = importSemesters(backup)
        val profileIdMap = importProfiles(backup, semesterIdMap)
        val courseStats = importCourses(backup, profileIdMap, resolutions)
        val reminderStats = importReminders(backup, courseStats.courseIdMap)
        importHomeworkNotes(backup)

        BackupImportResult(
            coursesAdded = courseStats.added,
            coursesOverwritten = courseStats.overwritten,
            coursesSkipped = courseStats.skipped,
            semestersProcessed = backup.semesters.size,
            profilesProcessed = backup.scheduleProfiles.size,
            reminderTasksAdded = reminderStats.tasksAdded,
            courseRemindersSaved = reminderStats.courseRemindersSaved,
        )
    }

    private suspend fun buildBackup(nowMillis: Long): TimetableBackup {
        val semesters = semesterDao.getAll().map { row ->
            BackupSemester(
                id = row.id,
                name = row.name,
                startDateEpochDay = row.startDateEpochDay,
                totalWeeks = row.totalWeeks,
                isActive = row.isActive,
                manualCurrentWeek = row.manualCurrentWeek,
                isArchived = row.isArchived,
                archivedAtEpochDay = row.archivedAtEpochDay,
            )
        }
        val profiles = profileDao.getAll().map { row ->
            BackupScheduleProfile(
                id = row.id,
                semesterId = row.semesterId,
                name = row.name,
                effectiveFromEpochDay = row.effectiveFromEpochDay,
                effectiveToEpochDay = row.effectiveToEpochDay,
                defaultClassMinutes = row.defaultClassMinutes,
                breakMinutes = row.breakMinutes,
                totalPeriods = row.totalPeriods,
                isActive = row.isActive,
            )
        }
        val periods = periodDao.getAll().map { row ->
            BackupSchedulePeriod(
                id = row.id,
                profileId = row.profileId,
                periodKey = row.periodKey,
                category = row.category,
                periodNumber = row.periodNumber,
                startMinuteOfDay = row.startMinuteOfDay,
                endMinuteOfDay = row.endMinuteOfDay,
                isOverridden = row.isOverridden,
            )
        }
        val courses = courseDao.getAll().map { row ->
            BackupCourse(
                id = row.id,
                profileId = row.profileId,
                name = row.name,
                teacher = row.teacher,
                location = row.location,
                colorHex = row.colorHex,
                isCustom = row.isCustom,
            )
        }
        val slots = timeSlotDao.getAll().map { row ->
            BackupTimeSlot(
                id = row.id,
                courseId = row.courseId,
                dayOfWeek = row.dayOfWeek,
                startPeriod = row.startPeriod,
                endPeriod = row.endPeriod,
                startWeek = row.startWeek,
                endWeek = row.endWeek,
                weekType = row.weekType,
                customWeeks = row.customWeeks,
            )
        }
        val tasks = reminderTaskDao.getAll().map { row ->
            BackupReminderTask(
                id = row.id,
                title = row.title,
                targetWeek = row.targetWeek,
                targetWeekday = row.targetWeekday,
                offsetDays = row.offsetDays,
                remindTime = row.remindTime,
                enabled = row.enabled,
                courseId = row.courseId,
            )
        }
        val courseReminders = courseReminderDao.getAll().map { row ->
            BackupCourseReminder(
                id = row.id,
                courseId = row.courseId,
                offsetMinutes = row.offsetMinutes,
                enabled = row.enabled,
            )
        }
        val notes = homeworkNoteRepository.getAll().map { row ->
            BackupHomeworkNote(
                id = row.id,
                courseName = row.courseName,
                noteDateEpochDay = row.noteDateEpochDay,
                content = row.content,
                remindAtEpochMillis = row.remindAtEpochMillis,
                createdAtMillis = row.createdAtMillis,
                updatedAtMillis = row.updatedAtMillis,
            )
        }
        return TimetableBackup(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.ROOT).format(Date(nowMillis)),
            semesters = semesters,
            scheduleProfiles = profiles,
            schedulePeriods = periods,
            courses = courses,
            timeSlots = slots,
            reminderTasks = tasks,
            courseReminders = courseReminders,
            homeworkNotes = notes,
        )
    }

    private suspend fun buildPreview(
        sourceName: String,
        backup: TimetableBackup,
    ): BackupImportPreview {
        val existingSemesters = semesterDao.getAll()
        val semesterKeyToId = buildMap {
            existingSemesters.sortedBy { it.id }.forEach { row ->
                val key = SemesterKey(row.name.trim(), row.startDateEpochDay, row.totalWeeks)
                if (key !in this) put(key, row.id)
            }
        }
        val backupSemesterToExisting = backup.semesters.associate { row ->
            row.id to semesterKeyToId[SemesterKey(row.name.trim(), row.startDateEpochDay, row.totalWeeks)]
        }

        val existingProfiles = profileDao.getAll()
        val profileKeyToId = buildMap {
            existingProfiles.sortedBy { it.id }.forEach { row ->
                val key = ProfileKey(
                    semesterId = row.semesterId,
                    name = row.name.trim(),
                    effectiveFrom = row.effectiveFromEpochDay,
                    effectiveTo = row.effectiveToEpochDay,
                    defaultClassMinutes = row.defaultClassMinutes,
                    breakMinutes = row.breakMinutes,
                    totalPeriods = row.totalPeriods,
                )
                if (key !in this) put(key, row.id)
            }
        }
        val backupProfileToExisting = backup.scheduleProfiles.mapNotNull { row ->
            val targetSemesterId = backupSemesterToExisting[row.semesterId] ?: return@mapNotNull null
            val targetProfileId = profileKeyToId[
                ProfileKey(
                    semesterId = targetSemesterId,
                    name = row.name.trim(),
                    effectiveFrom = row.effectiveFromEpochDay,
                    effectiveTo = row.effectiveToEpochDay,
                    defaultClassMinutes = row.defaultClassMinutes,
                    breakMinutes = row.breakMinutes,
                    totalPeriods = row.totalPeriods,
                ),
            ] ?: return@mapNotNull null
            row.id to targetProfileId
        }.toMap()

        val existingCoursesById = courseDao.getAll().associateBy { it.id }
        val existingCourseKeys = mutableMapOf<ExistingSlotKey, Long>()
        timeSlotDao.getAll().forEach { slot ->
            val course = existingCoursesById[slot.courseId] ?: return@forEach
            val pattern = normalizedPattern(
                weekType = slot.weekType,
                startWeek = slot.startWeek,
                endWeek = slot.endWeek,
                customWeeks = slot.customWeeks,
            ) ?: return@forEach
            val key = ExistingSlotKey(
                profileId = course.profileId,
                normalizedName = normalizeName(course.name),
                dayOfWeek = slot.dayOfWeek,
                startPeriod = slot.startPeriod,
                endPeriod = slot.endPeriod,
                pattern = pattern.canonical(),
                isCustom = course.isCustom,
            )
            existingCourseKeys.merge(key, course.id) { old, new -> minOf(old, new) }
        }

        val semestersById = backup.semesters.associateBy { it.id }
        val profilesById = backup.scheduleProfiles.associateBy { it.id }
        val backupSlotsByCourse = backup.timeSlots.groupBy { it.courseId }

        val previewCourses = backup.courses
            .sortedWith(compareBy<BackupCourse> { it.profileId }.thenBy { it.id })
            .map { course ->
                val targetProfileId = backupProfileToExisting[course.profileId]
                val normalizedName = normalizeName(course.name)
                val slots = backupSlotsByCourse[course.id].orEmpty().sortedWith(
                    compareBy<BackupTimeSlot> { it.dayOfWeek }.thenBy { it.startPeriod }.thenBy { it.id },
                )
                val existingId = if (targetProfileId != null) {
                    slots.mapNotNull { slot ->
                        val pattern = normalizedPattern(
                            weekType = slot.weekType,
                            startWeek = slot.startWeek,
                            endWeek = slot.endWeek,
                            customWeeks = slot.customWeeks,
                        ) ?: return@mapNotNull null
                        existingCourseKeys[
                            ExistingSlotKey(
                                profileId = targetProfileId,
                                normalizedName = normalizedName,
                                dayOfWeek = slot.dayOfWeek,
                                startPeriod = slot.startPeriod,
                                endPeriod = slot.endPeriod,
                                pattern = pattern.canonical(),
                                isCustom = course.isCustom,
                            ),
                        ]
                    }.minOrNull()
                } else {
                    null
                }
                val existing = existingId?.let { existingCoursesById[it] }
                val profile = profilesById[course.profileId]
                val semester = profile?.let { semestersById[it.semesterId] }
                BackupCoursePreview(
                    backupCourseId = course.id,
                    name = course.name.trim(),
                    teacher = course.teacher,
                    location = course.location,
                    semesterName = semester?.name ?: "未知学期",
                    profileName = profile?.name ?: "未知作息方案",
                    slotsSummary = if (slots.isEmpty()) "未安排上课时间" else slots.joinToString("；") { formatSlotSummary(it) },
                    duplicate = existing?.let {
                        BackupDuplicateInfo(
                            existingCourseId = it.id,
                            existingName = it.name,
                            existingTeacher = it.teacher,
                            existingLocation = it.location,
                        )
                    },
                    resolution = DuplicateResolution.SKIP,
                )
            }

        return BackupImportPreview(
            sourceName = sourceName,
            exportedAt = backup.exportedAt,
            counts = BackupCounts(
                semesters = backup.semesters.size,
                scheduleProfiles = backup.scheduleProfiles.size,
                schedulePeriods = backup.schedulePeriods.size,
                courses = backup.courses.size,
                timeSlots = backup.timeSlots.size,
                reminderTasks = backup.reminderTasks.size,
                courseReminders = backup.courseReminders.size,
                homeworkNotes = backup.homeworkNotes?.size ?: 0,
            ),
            courses = previewCourses,
        )
    }

    private suspend fun importSemesters(backup: TimetableBackup): Map<Long, Long> {
        val existing = semesterDao.getAll()
        val keyToExisting = buildMap {
            existing.sortedBy { it.id }.forEach { row ->
                val key = SemesterKey(row.name.trim(), row.startDateEpochDay, row.totalWeeks)
                if (key !in this) put(key, row)
            }
        }
        val idMap = mutableMapOf<Long, Long>()
        backup.semesters.sortedBy { it.id }.forEach { row ->
            val key = SemesterKey(row.name.trim(), row.startDateEpochDay, row.totalWeeks)
            val match = keyToExisting[key]
            val targetId = if (match != null) {
                semesterDao.update(
                    match.copy(
                        name = row.name.trim(),
                        startDateEpochDay = row.startDateEpochDay,
                        totalWeeks = row.totalWeeks,
                        isActive = row.isActive,
                        manualCurrentWeek = row.manualCurrentWeek,
                        isArchived = row.isArchived,
                        archivedAtEpochDay = row.archivedAtEpochDay,
                    ),
                )
                match.id
            } else {
                semesterDao.insert(
                    SemesterEntity(
                        id = 0,
                        name = row.name.trim(),
                        startDateEpochDay = row.startDateEpochDay,
                        totalWeeks = row.totalWeeks,
                        isActive = row.isActive,
                        manualCurrentWeek = row.manualCurrentWeek,
                        isArchived = row.isArchived,
                        archivedAtEpochDay = row.archivedAtEpochDay,
                    ),
                )
            }
            idMap[row.id] = targetId
        }

        val activeBackup = backup.semesters.filter { it.isActive }.minByOrNull { it.id }
        if (activeBackup != null) {
            val targetActiveId = idMap[activeBackup.id]
            semesterDao.getAll().forEach { row ->
                val shouldActive = row.id == targetActiveId
                if (row.isActive != shouldActive) {
                    semesterDao.update(row.copy(isActive = shouldActive))
                }
            }
        }
        return idMap
    }

    private suspend fun importProfiles(
        backup: TimetableBackup,
        semesterIdMap: Map<Long, Long>,
    ): Map<Long, Long> {
        val existingProfiles = profileDao.getAll()
        val keyToExisting = buildMap {
            existingProfiles.sortedBy { it.id }.forEach { row ->
                val key = ProfileKey(
                    semesterId = row.semesterId,
                    name = row.name.trim(),
                    effectiveFrom = row.effectiveFromEpochDay,
                    effectiveTo = row.effectiveToEpochDay,
                    defaultClassMinutes = row.defaultClassMinutes,
                    breakMinutes = row.breakMinutes,
                    totalPeriods = row.totalPeriods,
                )
                if (key !in this) put(key, row)
            }
        }
        val periodsByBackupProfile = backup.schedulePeriods.groupBy { it.profileId }
        val idMap = mutableMapOf<Long, Long>()

        backup.scheduleProfiles.sortedBy { it.id }.forEach { row ->
            val targetSemesterId = semesterIdMap[row.semesterId]
                ?: throw BackupValidationException("导入失败：找不到作息方案 ${row.name} 所属的学期")
            val key = ProfileKey(
                semesterId = targetSemesterId,
                name = row.name.trim(),
                effectiveFrom = row.effectiveFromEpochDay,
                effectiveTo = row.effectiveToEpochDay,
                defaultClassMinutes = row.defaultClassMinutes,
                breakMinutes = row.breakMinutes,
                totalPeriods = row.totalPeriods,
            )
            val match = keyToExisting[key]
            val entity = ScheduleProfileEntity(
                id = match?.id ?: 0L,
                semesterId = targetSemesterId,
                name = row.name.trim(),
                effectiveFromEpochDay = row.effectiveFromEpochDay,
                effectiveToEpochDay = row.effectiveToEpochDay,
                defaultClassMinutes = row.defaultClassMinutes,
                breakMinutes = row.breakMinutes,
                totalPeriods = row.totalPeriods,
                isActive = row.isActive,
            )
            val targetId = if (match != null) {
                profileDao.update(entity)
                match.id
            } else {
                profileDao.insert(entity)
            }
            idMap[row.id] = targetId

            val backupPeriods = periodsByBackupProfile[row.id].orEmpty()
            if (backupPeriods.isNotEmpty()) {
                periodDao.deleteByProfile(targetId)
                periodDao.insertAll(
                    backupPeriods.sortedBy { it.id }.map { period ->
                        SchedulePeriodEntity(
                            id = 0,
                            profileId = targetId,
                            periodKey = period.periodKey,
                            category = period.category,
                            periodNumber = period.periodNumber,
                            startMinuteOfDay = period.startMinuteOfDay,
                            endMinuteOfDay = period.endMinuteOfDay,
                            isOverridden = period.isOverridden,
                        )
                    },
                )
            }
        }

        backup.scheduleProfiles.groupBy { semesterIdMap[it.semesterId] ?: it.semesterId }.forEach { (targetSemesterId, rows) ->
            val activeRow = rows.filter { it.isActive }.minByOrNull { it.id } ?: return@forEach
            val activeProfileId = idMap[activeRow.id] ?: return@forEach
            profileDao.deactivateOthers(targetSemesterId, activeProfileId)
            val active = profileDao.getById(activeProfileId)
            if (active != null && !active.isActive) {
                profileDao.update(active.copy(isActive = true))
            }
        }
        return idMap
    }

    private suspend fun importCourses(
        backup: TimetableBackup,
        profileIdMap: Map<Long, Long>,
        resolutions: Map<Long, DuplicateResolution>,
    ): CourseImportStats {
        val slotsByCourse = backup.timeSlots.groupBy { it.courseId }
        val courseIdMap = mutableMapOf<Long, Long>()
        var added = 0
        var overwritten = 0
        var skipped = 0

        backup.courses.sortedBy { it.id }.forEach { row ->
            val targetProfileId = profileIdMap[row.profileId]
                ?: throw BackupValidationException("导入失败：找不到课程 ${row.name} 所属的作息方案")
            val slots = slotsByCourse[row.id].orEmpty()
            val resolution = resolutions[row.id] ?: DuplicateResolution.SKIP
            val duplicateId = findDuplicateCourseId(
                profileId = targetProfileId,
                course = row,
                slots = slots,
            )

            if (duplicateId != null && resolution == DuplicateResolution.SKIP) {
                courseIdMap[row.id] = duplicateId
                skipped++
                return@forEach
            }

            if (duplicateId != null && resolution == DuplicateResolution.OVERWRITE) {
                val existing = courseDao.getById(duplicateId)
                if (existing != null) {
                    courseDao.update(
                        existing.copy(
                            name = row.name.trim(),
                            teacher = row.teacher?.trim()?.takeIf { it.isNotBlank() },
                            location = row.location?.trim()?.takeIf { it.isNotBlank() },
                            colorHex = row.colorHex,
                            isCustom = row.isCustom,
                        ),
                    )
                    timeSlotDao.deleteByCourseId(duplicateId)
                    insertTimeSlots(targetCourseId = duplicateId, slots = slots)
                    courseIdMap[row.id] = duplicateId
                    overwritten++
                    return@forEach
                }
            }

            val newCourseId = courseDao.upsert(
                CourseEntity(
                    id = 0,
                    profileId = targetProfileId,
                    name = row.name.trim(),
                    teacher = row.teacher?.trim()?.takeIf { it.isNotBlank() },
                    location = row.location?.trim()?.takeIf { it.isNotBlank() },
                    colorHex = row.colorHex,
                    isCustom = row.isCustom,
                ),
            )
            insertTimeSlots(targetCourseId = newCourseId, slots = slots)
            courseIdMap[row.id] = newCourseId
            added++
        }
        return CourseImportStats(
            added = added,
            overwritten = overwritten,
            skipped = skipped,
            courseIdMap = courseIdMap,
        )
    }

    private suspend fun findDuplicateCourseId(
        profileId: Long,
        course: BackupCourse,
        slots: List<BackupTimeSlot>,
    ): Long? {
        val normalizedName = normalizeName(course.name)
        var matchedId: Long? = null
        for (slot in slots) {
            val pattern = normalizedPattern(
                weekType = slot.weekType,
                startWeek = slot.startWeek,
                endWeek = slot.endWeek,
                customWeeks = slot.customWeeks,
            ) ?: continue
            val found = courseDao.findDuplicate(
                profileId = profileId,
                normalizedName = normalizedName,
                dayOfWeek = slot.dayOfWeek,
                startPeriod = slot.startPeriod,
                endPeriod = slot.endPeriod,
                weekType = pattern.weekType.name,
                startWeek = pattern.startWeek,
                endWeek = pattern.endWeek,
                customWeeks = pattern.customWeeksText,
                isCustom = course.isCustom,
            ) ?: continue
            matchedId = if (matchedId == null) found.id else minOf(matchedId, found.id)
        }
        return matchedId
    }

    private suspend fun insertTimeSlots(
        targetCourseId: Long,
        slots: List<BackupTimeSlot>,
    ) {
        slots.sortedBy { it.id }.forEach { slot ->
            val pattern = normalizedPattern(
                weekType = slot.weekType,
                startWeek = slot.startWeek,
                endWeek = slot.endWeek,
                customWeeks = slot.customWeeks,
            ) ?: return@forEach
            timeSlotDao.upsert(
                TimeSlotEntity(
                    id = 0,
                    courseId = targetCourseId,
                    dayOfWeek = slot.dayOfWeek,
                    startPeriod = slot.startPeriod,
                    endPeriod = slot.endPeriod,
                    startWeek = pattern.startWeek,
                    endWeek = pattern.endWeek,
                    weekType = pattern.weekType.name,
                    customWeeks = pattern.customWeeksText,
                ),
            )
        }
    }

    private suspend fun importReminders(
        backup: TimetableBackup,
        courseIdMap: Map<Long, Long>,
    ): ReminderImportStats {
        val existingTaskKeys = reminderTaskDao.getAll().map { row ->
            ReminderTaskKey(
                title = row.title.trim(),
                targetWeek = row.targetWeek,
                targetWeekday = row.targetWeekday,
                offsetDays = row.offsetDays,
                remindTime = row.remindTime,
                enabled = row.enabled,
                courseId = row.courseId,
            )
        }.toMutableSet()
        var tasksAdded = 0
        backup.reminderTasks.sortedBy { it.id }.forEach { row ->
            val mappedCourseId = row.courseId?.let { courseIdMap[it] }
            val key = ReminderTaskKey(
                title = row.title.trim(),
                targetWeek = row.targetWeek,
                targetWeekday = row.targetWeekday,
                offsetDays = row.offsetDays,
                remindTime = row.remindTime,
                enabled = row.enabled,
                courseId = mappedCourseId,
            )
            if (existingTaskKeys.add(key)) {
                reminderTaskDao.insert(
                    ReminderTaskEntity(
                        id = 0,
                        title = row.title.trim(),
                        targetWeek = row.targetWeek,
                        targetWeekday = row.targetWeekday,
                        offsetDays = row.offsetDays,
                        remindTime = row.remindTime,
                        enabled = row.enabled,
                        courseId = mappedCourseId,
                    ),
                )
                tasksAdded++
            }
        }

        var courseRemindersSaved = 0
        backup.courseReminders.sortedBy { it.id }.forEach { row ->
            val targetCourseId = courseIdMap[row.courseId] ?: return@forEach
            val existing = courseReminderDao.getByCourseId(targetCourseId)
            if (existing != null) {
                courseReminderDao.update(
                    existing.copy(
                        offsetMinutes = row.offsetMinutes,
                        enabled = row.enabled,
                    ),
                )
            } else {
                courseReminderDao.insert(
                    CourseReminderEntity(
                        id = 0,
                        courseId = targetCourseId,
                        offsetMinutes = row.offsetMinutes,
                        enabled = row.enabled,
                    ),
                )
            }
            courseRemindersSaved++
        }
        return ReminderImportStats(
            tasksAdded = tasksAdded,
            courseRemindersSaved = courseRemindersSaved,
        )
    }

    private suspend fun importHomeworkNotes(backup: TimetableBackup) {
        val notes = backup.homeworkNotes ?: return
        val nameToId = courseDao.getAll().associate { normalizeName(it.name) to it.id }
        homeworkNoteRepository.replaceAll(
            notes.map { row ->
                HomeworkNote(
                    id = 0,
                    courseId = nameToId[normalizeName(row.courseName)],
                    courseName = row.courseName.trim(),
                    noteDateEpochDay = row.noteDateEpochDay,
                    content = row.content,
                    imagePaths = null,
                    remindAtEpochMillis = row.remindAtEpochMillis,
                    createdAtMillis = row.createdAtMillis,
                    updatedAtMillis = row.updatedAtMillis,
                )
            },
        )
    }

    private fun readBackupText(uri: Uri): String {
        val bytes = try {
            contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BACKUP_BYTES) {
                        throw BackupValidationException("备份文件过大（上限 ${MAX_BACKUP_BYTES / 1024 / 1024} MB）")
                    }
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            } ?: throw BackupValidationException("无法读取所选文件，请重新选择")
        } catch (error: BackupValidationException) {
            throw error
        } catch (error: Exception) {
            throw BackupValidationException("读取备份文件失败：${error.message ?: "无法访问所选文件"}")
        }
        return bytes.toString(Charsets.UTF_8)
    }

    private fun queryDisplayName(uri: Uri): String {
        val queried = runCatching {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column >= 0) cursor.getString(column) else null
                } else {
                    null
                }
            }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: "备份文件"
    }

    private fun normalizedPattern(
        weekType: String,
        startWeek: Int,
        endWeek: Int,
        customWeeks: String,
    ): NormalizedWeekPattern? {
        val type = WeekType.entries.firstOrNull { it.name == weekType } ?: return null
        val weeks = if (type == WeekType.CUSTOM) {
            parseBackupCustomWeeks(customWeeks) ?: return null
        } else {
            emptyList()
        }
        return NormalizedWeekPattern.from(
            weekType = type,
            startWeek = startWeek,
            endWeek = endWeek,
            customWeeks = weeks,
        )
    }

    private fun formatSlotSummary(slot: BackupTimeSlot): String {
        val weekday = when (slot.dayOfWeek) {
            1 -> "周一"
            2 -> "周二"
            3 -> "周三"
            4 -> "周四"
            5 -> "周五"
            6 -> "周六"
            7 -> "周日"
            else -> "周${slot.dayOfWeek}"
        }
        val weekText = when (slot.weekType) {
            WeekType.ALL.name -> "${slot.startWeek}-${slot.endWeek}周"
            WeekType.ODD.name -> "${slot.startWeek}-${slot.endWeek}周（单）"
            WeekType.EVEN.name -> "${slot.startWeek}-${slot.endWeek}周（双）"
            WeekType.CUSTOM.name -> "自定义周次 ${
                parseBackupCustomWeeks(slot.customWeeks).orEmpty().joinToString(",")
            }"
            else -> "${slot.startWeek}-${slot.endWeek}周"
        }
        return "$weekday 第${slot.startPeriod}-${slot.endPeriod}节 $weekText"
    }

    private fun normalizeName(value: String): String = value.trim().lowercase(Locale.ROOT)

    private data class SemesterKey(
        val name: String,
        val startDateEpochDay: Long,
        val totalWeeks: Int,
    )

    private data class ProfileKey(
        val semesterId: Long,
        val name: String,
        val effectiveFrom: Long?,
        val effectiveTo: Long?,
        val defaultClassMinutes: Int,
        val breakMinutes: Int,
        val totalPeriods: Int,
    )

    private data class ExistingSlotKey(
        val profileId: Long,
        val normalizedName: String,
        val dayOfWeek: Int,
        val startPeriod: Int,
        val endPeriod: Int,
        val pattern: String,
        val isCustom: Boolean,
    )

    private data class ReminderTaskKey(
        val title: String,
        val targetWeek: Int,
        val targetWeekday: Int,
        val offsetDays: Int,
        val remindTime: String,
        val enabled: Boolean,
        val courseId: Long?,
    )

    private data class CourseImportStats(
        val added: Int,
        val overwritten: Int,
        val skipped: Int,
        val courseIdMap: Map<Long, Long>,
    )

    private data class ReminderImportStats(
        val tasksAdded: Int,
        val courseRemindersSaved: Int,
    )

    private companion object {
        const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}
