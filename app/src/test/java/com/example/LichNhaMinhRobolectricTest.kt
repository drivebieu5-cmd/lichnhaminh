package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.TimetableEntry
import com.example.data.model.BriefingSection
import com.example.data.model.RepeatMode
import com.example.data.repository.SettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LichNhaMinhRobolectricTest {

    @Test
    fun `settings repository persists alarm schedule weather and voice prefs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        repo.update {
            it.copy(
                alarmHour = 6,
                alarmMinute = 35,
                alarmDaysOfWeek = setOf(1, 2, 3, 4, 5),
                weatherLocationName = "Đà Nẵng",
                weatherForecastDays = 7,
                weatherWifiOnly = false,
                repeatMode = RepeatMode.TWICE,
                kid1Name = "Bé An",
                kid2Name = "Bé Bình",
                readOrder = listOf(
                    BriefingSection.LUNAR_DATE,
                    BriefingSection.TIME,
                    BriefingSection.GREGORIAN_DATE,
                    BriefingSection.WEATHER,
                    BriefingSection.KID_1,
                    BriefingSection.KID_2
                )
            )
        }

        val reloaded = SettingsRepository(context).current()
        assertEquals(6, reloaded.alarmHour)
        assertEquals(35, reloaded.alarmMinute)
        assertEquals(setOf(1, 2, 3, 4, 5), reloaded.alarmDaysOfWeek)
        assertEquals("Đà Nẵng", reloaded.weatherLocationName)
        assertEquals(7, reloaded.weatherForecastDays)
        assertEquals(false, reloaded.weatherWifiOnly)
        assertEquals(RepeatMode.TWICE, reloaded.repeatMode)
        assertEquals("Bé An", reloaded.kid1Name)
        assertEquals(BriefingSection.LUNAR_DATE, reloaded.readOrder.first())
    }

    @Test
    fun `room timetable stores and separates both kids profiles`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.timetableDao()
            val id1 = dao.insert(
                TimetableEntry(
                    profileId = 1,
                    dayOfWeek = 1,
                    session = TimetableEntry.SESSION_MORNING,
                    periodNumber = 1,
                    startTime = "07:00",
                    subjectName = "Tiếng Việt",
                    supplies = "Vở tập viết"
                )
            )
            dao.insert(
                TimetableEntry(
                    profileId = 2,
                    dayOfWeek = 1,
                    session = TimetableEntry.SESSION_AFTERNOON,
                    periodNumber = 2,
                    startTime = "14:15",
                    subjectName = "Thể dục",
                    supplies = "Giày thể thao"
                )
            )

            val kid1Mon = dao.getForProfileAndDay(1, 1)
            val kid2Mon = dao.getForProfileAndDay(2, 1)
            assertEquals(1, kid1Mon.size)
            assertEquals("Tiếng Việt", kid1Mon.first().subjectName)
            assertEquals(1, kid2Mon.size)
            assertEquals("Thể dục", kid2Mon.first().subjectName)

            dao.deleteById(id1)
            assertTrue(dao.getForProfileAndDay(1, 1).isEmpty())
            assertEquals(1, dao.getForProfileAndDay(2, 1).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `app name matches Vietnamese title`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Lịch Nhà Mình", context.getString(R.string.app_name))
    }
}
