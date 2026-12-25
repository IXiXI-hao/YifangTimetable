package com.yifang.timetable.data.model

import javax.inject.Inject
import javax.inject.Singleton

data class ResolvedScheduleProfile(
    val profile: ScheduleProfile,
    val matchedByDate: Boolean,
)

/**
 * 当前生效作息方案选择逻辑：
 * 1. 优先按当天日期匹配 effectiveFrom / effectiveTo；
 * 2. 匹配不到时，用 isActive 补检；
 * 3. 两者都没有结果时返回 null。
 */
@Singleton
class CurrentScheduleResolver @Inject constructor() {
    fun resolve(
        profiles: List<ScheduleProfile>,
        todayEpochDay: Long,
    ): ResolvedScheduleProfile? {
        if (profiles.isEmpty()) return null

        val dateMatches = profiles.filter { matchesDate(it, todayEpochDay) }
        if (dateMatches.isNotEmpty()) {
            val chosen = dateMatches.sortedWith(
                compareByDescending<ScheduleProfile> { it.isActive }
                    .thenByDescending { it.effectiveFromEpochDay ?: Long.MIN_VALUE }
                    .thenBy { it.id },
            ).first()
            return ResolvedScheduleProfile(profile = chosen, matchedByDate = true)
        }

        val active = profiles
            .filter { it.isActive }
            .minByOrNull { it.id }
            ?: return null
        return ResolvedScheduleProfile(profile = active, matchedByDate = false)
    }

    private fun matchesDate(profile: ScheduleProfile, todayEpochDay: Long): Boolean {
        val from = profile.effectiveFromEpochDay
        val to = profile.effectiveToEpochDay
        if (from == null && to == null) return false
        if (from != null && todayEpochDay < from) return false
        if (to != null && todayEpochDay > to) return false
        return true
    }
}