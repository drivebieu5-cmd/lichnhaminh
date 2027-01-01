package com.example.data.repository

import com.example.data.db.TimetableDao
import com.example.data.db.TimetableEntry
import kotlinx.coroutines.flow.Flow

class TimetableRepository(private val dao: TimetableDao) {
    val allEntries: Flow<List<TimetableEntry>> = dao.observeAll()

    fun observeForProfileAndDay(profileId: Int, dayOfWeek: Int): Flow<List<TimetableEntry>> =
        dao.observeForProfileAndDay(profileId, dayOfWeek)

    suspend fun getForProfileAndDay(profileId: Int, dayOfWeek: Int): List<TimetableEntry> =
        dao.getForProfileAndDay(profileId, dayOfWeek)

    suspend fun save(entry: TimetableEntry): Long =
        if (entry.id == 0L) {
            dao.insert(entry)
        } else {
            dao.update(entry)
            entry.id
        }

    suspend fun delete(entry: TimetableEntry) = dao.delete(entry)

    suspend fun deleteById(id: Long) = dao.deleteById(id)
}
