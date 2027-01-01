package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {
    @Query(
        "SELECT * FROM timetable_entries " +
            "ORDER BY profileId ASC, dayOfWeek ASC, " +
            "CASE WHEN session = 'MORNING' THEN 0 ELSE 1 END ASC, " +
            "periodNumber ASC, startTime ASC"
    )
    fun observeAll(): Flow<List<TimetableEntry>>

    @Query(
        "SELECT * FROM timetable_entries " +
            "WHERE profileId = :profileId AND dayOfWeek = :dayOfWeek " +
            "ORDER BY CASE WHEN session = 'MORNING' THEN 0 ELSE 1 END ASC, " +
            "periodNumber ASC, startTime ASC"
    )
    fun observeForProfileAndDay(profileId: Int, dayOfWeek: Int): Flow<List<TimetableEntry>>

    @Query(
        "SELECT * FROM timetable_entries " +
            "WHERE profileId = :profileId AND dayOfWeek = :dayOfWeek " +
            "ORDER BY CASE WHEN session = 'MORNING' THEN 0 ELSE 1 END ASC, " +
            "periodNumber ASC, startTime ASC"
    )
    suspend fun getForProfileAndDay(profileId: Int, dayOfWeek: Int): List<TimetableEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TimetableEntry): Long

    @Update
    suspend fun update(entry: TimetableEntry)

    @Delete
    suspend fun delete(entry: TimetableEntry)

    @Query("DELETE FROM timetable_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}
