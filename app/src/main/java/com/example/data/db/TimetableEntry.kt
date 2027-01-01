package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local timetable entry for either child (profileId = 1 or 2).
 * dayOfWeek uses ISO convention: 1 = Thứ Hai .. 7 = Chủ Nhật.
 * session: "MORNING" (Buổi sáng) or "AFTERNOON" (Buổi chiều).
 */
@Entity(tableName = "timetable_entries")
data class TimetableEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Int,
    val dayOfWeek: Int,
    val session: String,
    val periodNumber: Int,
    val startTime: String,
    val subjectName: String,
    val supplies: String = ""
) {
    companion object {
        const val SESSION_MORNING = "MORNING"
        const val SESSION_AFTERNOON = "AFTERNOON"
    }
}
