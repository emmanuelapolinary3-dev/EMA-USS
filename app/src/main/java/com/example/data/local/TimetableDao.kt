package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {
    @Query("SELECT * FROM saved_timetables ORDER BY createdAtMillis DESC")
    fun observeSavedTimetables(): Flow<List<SavedTimetableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetable(entity: SavedTimetableEntity)

    @Query("DELETE FROM saved_timetables WHERE id = :id")
    suspend fun deleteTimetableById(id: String)

    @Query("SELECT * FROM school_profile WHERE id = 1 LIMIT 1")
    fun observeSchoolProfile(): Flow<SchoolProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolProfile(profile: SchoolProfileEntity)

    @Query("SELECT * FROM school_timetable_state WHERE id = 1 LIMIT 1")
    fun observeSchoolTimetableState(): Flow<SchoolTimetableStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolTimetableState(state: SchoolTimetableStateEntity)
}
