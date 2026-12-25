package com.yifang.timetable.data.repository

import com.yifang.timetable.data.local.SemesterDao
import com.yifang.timetable.data.model.SemesterCalculator
import com.yifang.timetable.data.model.SemesterPhase
import com.yifang.timetable.data.repository.toDomain
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 学期结束自动归档：FINISHED 且非手动周次覆盖时，把当前 active 学期标记为归档。
 * 已归档行不重复写入，archivedAtEpochDay 保留首次归档当天；Mutex 防止并发重入。
 */
@Singleton
class SemesterArchiveCoordinator @Inject constructor(
    private val semesterDao: SemesterDao,
) {
    private val mutex = Mutex()

    suspend fun ensureArchived(todayEpochDay: Long) = mutex.withLock {
        val active = semesterDao.getActiveOnce() ?: return@withLock
        if (active.isArchived) return@withLock
        val status = SemesterCalculator.status(active.toDomain(), todayEpochDay)
        if (status.phase == SemesterPhase.FINISHED && !status.isManualOverride) {
            semesterDao.archive(active.id, todayEpochDay)
        }
    }
}
