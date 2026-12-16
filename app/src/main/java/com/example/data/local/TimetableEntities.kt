package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_timetables")
data class SavedTimetableEntity(
    @PrimaryKey val id: String,
    val title: String,
    val examScopeName: String,
    val oLevelTypeCode: String,
    val startDateIso: String,
    val endDateIso: String,
    val workingDaysCount: Int,
    val totalScheduledPapers: Int,
    val compressedMode: Boolean,
    val createdAtMillis: Long,
    val timetableJson: String
)

@Entity(tableName = "school_profile")
data class SchoolProfileEntity(
    @PrimaryKey val id: Int = 1,
    val configJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "school_timetable_state")
data class SchoolTimetableStateEntity(
    @PrimaryKey val id: Int = 1,
    val inputJson: String,
    val generatedJson: String?,
    val updatedAtMillis: Long
)
