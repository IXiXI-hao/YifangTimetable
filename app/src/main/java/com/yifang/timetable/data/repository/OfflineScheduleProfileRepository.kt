package com.yifang.timetable.data.repository

import androidx.room.withTransaction
import com.yifang.timetable.data.local.AppDatabase
import com.yifang.timetable.data.local.SchedulePeriodDao
import com.yifang.timetable.data.local.ScheduleProfileDao
import com.yifang.timetable.data.model.CurrentScheduleResolver
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.ScheduleProfile
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.ScheduleTimeCalculator
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class OfflineScheduleProfileRepository @Inject constructor(
    private val database: AppDatabase,
    private val scheduleProfileDao: ScheduleProfileDao,
    private val schedulePeriodDao: SchedulePeriodDao,
    private val currentScheduleResolver: CurrentScheduleResolver,
) : ScheduleProfileRepository {
    override fun observeBySemester(semesterId: Long): Flow<List<ScheduleProfile>> =
        scheduleProfileDao.observeBySemester(semesterId).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeBySemesterWithPeriods(
        semesterId: Long,
    ): Flow<List<ScheduleProfileWithPeriods>> = combine(
        scheduleProfileDao.observeBySemester(semesterId),
        schedulePeriodDao.observeAll(),
    ) { profileEntities, periodEntities ->
        val periodsByProfile = periodEntities
            .map { it.toDomain() }
            .groupBy { it.profileId }
        profileEntities.map { entity ->
            val profile = entity.toDomain()
            ScheduleProfileWithPeriods(
                profile = profile,
                periods = ScheduleTimeCalculator.sortedForDisplay(
                    periodsByProfile[profile.id].orEmpty(),
                ),
            )
        }
    }

    override fun observeCurrent(
        semesterId: Long,
        todayEpochDay: Long,
    ): Flow<ScheduleProfileWithPeriods?> =
        observeBySemesterWithPeriods(semesterId).map { profiles ->
            val resolved = currentScheduleResolver.resolve(
                profiles = profiles.map { it.profile },
                todayEpochDay = todayEpochDay,
            ) ?: return@map null
            profiles.firstOrNull { it.profile.id == resolved.profile.id }
        }

    override fun observeActive(semesterId: Long): Flow<ScheduleProfile?> =
        scheduleProfileDao.observeActive(semesterId).map { entity -> entity?.toDomain() }

    override fun observePeriods(profileId: Long): Flow<List<SchedulePeriod>> =
        schedulePeriodDao.observeByProfile(profileId).map { entities ->
            ScheduleTimeCalculator.sortedForDisplay(entities.map { it.toDomain() })
        }

    override suspend fun getById(id: Long): ScheduleProfile? =
        scheduleProfileDao.getById(id)?.toDomain()

    override suspend fun getPeriods(profileId: Long): List<SchedulePeriod> =
        ScheduleTimeCalculator.sortedForDisplay(
            schedulePeriodDao.getByProfile(profileId).map { it.toDomain() },
        )

    override suspend fun save(profile: ScheduleProfile): Long {
        val existingPeriods = if (profile.id != 0L) getPeriods(profile.id) else emptyList()
        val periods = if (existingPeriods.isNotEmpty()) {
            existingPeriods
        } else {
            ScheduleTimeCalculator.buildPeriods(
                profileId = profile.id,
                classMinutes = profile.defaultClassMinutes,
                breakMinutes = profile.breakMinutes,
                totalPeriods = profile.totalPeriods,
            )
        }
        return saveProfileWithPeriods(profile, periods)
    }

    override suspend fun saveProfileWithPeriods(
        profile: ScheduleProfile,
        periods: List<SchedulePeriod>,
    ): Long = database.withTransaction {
        val entity = profile.toEntity()
        val existing = if (profile.id != 0L) scheduleProfileDao.getById(profile.id) else null
        val savedId = if (existing != null) {
            // UPDATE 不会触发外键级联删除，避免保存作息时误删该方案下的课程与节次。
            scheduleProfileDao.update(entity)
            profile.id
        } else {
            scheduleProfileDao.insert(entity.copy(id = 0))
        }

        if (profile.isActive) {
            scheduleProfileDao.deactivateOthers(profile.semesterId, savedId)
        }

        schedulePeriodDao.deleteByProfile(savedId)
        val normalizedPeriods = ScheduleTimeCalculator.buildPeriods(
            profileId = savedId,
            classMinutes = profile.defaultClassMinutes,
            breakMinutes = profile.breakMinutes,
            totalPeriods = profile.totalPeriods,
            existing = periods.map { it.copy(profileId = savedId) },
        )
        schedulePeriodDao.insertAll(
            normalizedPeriods.map { period ->
                period.copy(id = 0L, profileId = savedId).toEntity()
            },
        )
        savedId
    }

    override suspend fun deleteById(id: Long) {
        database.withTransaction {
            scheduleProfileDao.deleteById(id)
        }
    }

    override suspend fun setActive(profileId: Long, active: Boolean) {
        database.withTransaction {
            val existing = scheduleProfileDao.getById(profileId) ?: return@withTransaction
            if (active) {
                scheduleProfileDao.update(existing.copy(isActive = true))
                scheduleProfileDao.deactivateOthers(existing.semesterId, profileId)
            } else {
                scheduleProfileDao.update(existing.copy(isActive = false))
            }
        }
    }
}