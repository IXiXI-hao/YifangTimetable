package com.yifang.timetable.data.repository

import androidx.room.withTransaction
import com.yifang.timetable.data.local.AppDatabase
import com.yifang.timetable.data.local.SchedulePeriodDao
import com.yifang.timetable.data.local.ScheduleProfileDao
import com.yifang.timetable.data.local.SemesterDao
import com.yifang.timetable.data.model.DEFAULT_BREAK_MINUTES
import com.yifang.timetable.data.model.DEFAULT_CLASS_MINUTES
import com.yifang.timetable.data.model.DEFAULT_TOTAL_PERIODS
import com.yifang.timetable.data.model.ScheduleTimeCalculator
import com.yifang.timetable.data.model.Semester
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class OfflineSemesterRepository @Inject constructor(
    private val database: AppDatabase,
    private val semesterDao: SemesterDao,
    private val scheduleProfileDao: ScheduleProfileDao,
    private val schedulePeriodDao: SchedulePeriodDao,
) : SemesterRepository {
    override fun observeAll(): Flow<List<Semester>> =
        semesterDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeActive(): Flow<Semester?> =
        semesterDao.observeActive().map { entity -> entity?.toDomain() }

    override fun observeById(id: Long): Flow<Semester?> =
        semesterDao.observeById(id).map { entity -> entity?.toDomain() }

    override fun observeArchived(): Flow<List<Semester>> =
        semesterDao.observeArchived().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getActiveOnce(): Semester? =
        semesterDao.getActiveOnce()?.toDomain()

    override suspend fun getById(id: Long): Semester? =
        semesterDao.getById(id)?.toDomain()

    override suspend fun save(semester: Semester): Long {
        val entity = semester.toEntity()
        val existing = if (semester.id != 0L) semesterDao.getById(semester.id) else null
        return if (existing != null) {
            // 使用 UPDATE 避免 REPLACE 删除父行导致作息方案、课程级联删除。
            semesterDao.update(entity)
            semester.id
        } else {
            semesterDao.insert(entity.copy(id = 0))
        }
    }

    override suspend fun archive(id: Long, archivedAtEpochDay: Long) {
        semesterDao.archive(id, archivedAtEpochDay)
    }

    override suspend fun createNewSemester(
        name: String,
        startDateEpochDay: Long,
        totalWeeks: Int,
        todayEpochDay: Long,
    ): Long = database.withTransaction {
        semesterDao.getAll().forEach { row ->
            if (row.isActive) {
                semesterDao.update(
                    row.copy(
                        isActive = false,
                        isArchived = true,
                        archivedAtEpochDay = row.archivedAtEpochDay ?: todayEpochDay,
                    ),
                )
            }
        }

        val newSemesterId = semesterDao.insert(
            com.yifang.timetable.data.local.SemesterEntity(
                id = 0,
                name = name.trim(),
                startDateEpochDay = startDateEpochDay,
                totalWeeks = totalWeeks,
                isActive = true,
                manualCurrentWeek = null,
                isArchived = false,
                archivedAtEpochDay = null,
            ),
        )

        val previousProfile = scheduleProfileDao.getAll().sortedBy { it.id }.lastOrNull()
        val classMinutes = previousProfile?.defaultClassMinutes ?: DEFAULT_CLASS_MINUTES
        val breakMinutes = previousProfile?.breakMinutes ?: DEFAULT_BREAK_MINUTES
        val totalPeriods = previousProfile?.totalPeriods ?: DEFAULT_TOTAL_PERIODS

        val newProfileId = scheduleProfileDao.insert(
            com.yifang.timetable.data.local.ScheduleProfileEntity(
                id = 0,
                semesterId = newSemesterId,
                name = "默认课表",
                effectiveFromEpochDay = null,
                effectiveToEpochDay = null,
                defaultClassMinutes = classMinutes,
                breakMinutes = breakMinutes,
                totalPeriods = totalPeriods,
                isActive = true,
            ),
        )

        val periods = ScheduleTimeCalculator.buildPeriods(
            profileId = newProfileId,
            classMinutes = classMinutes,
            breakMinutes = breakMinutes,
            totalPeriods = totalPeriods,
        ).map { it.toEntity() }
        schedulePeriodDao.insertAll(periods)

        newSemesterId
    }

    override suspend fun deleteById(id: Long) {
        semesterDao.deleteById(id)
    }
}
