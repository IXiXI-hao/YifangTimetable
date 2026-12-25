package com.yifang.timetable.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedule_periods",
    foreignKeys = [
        ForeignKey(
            entity = ScheduleProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["profileId"]),
        Index(value = ["profileId", "periodKey"], unique = true),
    ],
)
data class SchedulePeriodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileId: Long,
    val periodKey: String,
    val category: String,
    val periodNumber: Int? = null,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val isOverridden: Boolean = false,
)