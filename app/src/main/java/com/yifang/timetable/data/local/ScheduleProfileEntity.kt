package com.yifang.timetable.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedule_profiles",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["semesterId"])],
)
data class ScheduleProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val semesterId: Long,
    val name: String,
    val effectiveFromEpochDay: Long? = null,
    val effectiveToEpochDay: Long? = null,
    val defaultClassMinutes: Int = 45,
    val breakMinutes: Int = 10,
    val totalPeriods: Int = 12,
    val isActive: Boolean,
)