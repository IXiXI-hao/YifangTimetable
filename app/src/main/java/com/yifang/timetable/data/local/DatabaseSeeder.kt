package com.yifang.timetable.data.local

import android.util.Log
import androidx.room.withTransaction
import com.yifang.timetable.data.model.ScheduleTimeCalculator
import com.yifang.timetable.data.repository.toEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseSeeder @Inject constructor(
    private val database: AppDatabase,
    private val semesterDao: SemesterDao,
    private val scheduleProfileDao: ScheduleProfileDao,
    private val schedulePeriodDao: SchedulePeriodDao,
    private val courseDao: CourseDao,
    private val timeSlotDao: TimeSlotDao,
) {
    suspend fun seedIfNeeded() {
        val seeded = database.withTransaction {
            if (semesterDao.count() > 0) {
                return@withTransaction false
            }

            semesterDao.insertAll(SeedData.semesters)
            scheduleProfileDao.insertAll(SeedData.scheduleProfiles)
            val periods = SeedData.scheduleProfiles.flatMap { profile ->
                ScheduleTimeCalculator.buildPeriods(
                    profileId = profile.id,
                    classMinutes = profile.defaultClassMinutes,
                    breakMinutes = profile.breakMinutes,
                    totalPeriods = profile.totalPeriods,
                ).map { it.toEntity() }
            }
            schedulePeriodDao.insertAll(periods)
            courseDao.insertAll(SeedData.courses)
            timeSlotDao.insertAll(SeedData.timeSlots)
            true
        }

        Log.i(
            TAG,
            if (seeded) {
                "Seed completed: semesters=${semesterDao.count()}, profiles=${scheduleProfileDao.count()}, " +
                    "periods=${schedulePeriodDao.count()}, courses=${courseDao.count()}, " +
                    "timeSlots=${timeSlotDao.count()}"
            } else {
                "Seed skipped: database already contains data"
            },
        )
    }

    private companion object {
        const val TAG = "DatabaseSeeder"
    }
}