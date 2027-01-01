package com.example

import com.example.alarm.AlarmScheduler
import com.example.calendar.VietnameseLunarCalendar
import com.example.data.db.TimetableEntry
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.DailyWeather
import com.example.data.model.WeatherForecast
import com.example.tts.MorningBriefingBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LichNhaMinhUnitTest {

    @Test
    fun `lunar calendar converts known Tet Nguyen Dan dates accurately`() {
        // 29/01/2025 = Mùng 1 Tết Ất Tỵ
        val tet2025 = VietnameseLunarCalendar.getInfo(29, 1, 2025)
        assertEquals(1, tet2025.lunarDay)
        assertEquals(1, tet2025.lunarMonth)
        assertEquals(2025, tet2025.lunarYear)
        assertEquals("Ất Tỵ", tet2025.canChiYear)
        assertEquals("Mùng 1 Tết Nguyên Đán", tet2025.festivalNote)

        // 17/02/2026 = Mùng 1 Tết Bính Ngọ
        val tet2026 = VietnameseLunarCalendar.getInfo(17, 2, 2026)
        assertEquals(1, tet2026.lunarDay)
        assertEquals(1, tet2026.lunarMonth)
        assertEquals(2026, tet2026.lunarYear)
        assertEquals("Bính Ngọ", tet2026.canChiYear)

        // 06/02/2027 = Mùng 1 Tết Đinh Mùi
        val tet2027 = VietnameseLunarCalendar.getInfo(6, 2, 2027)
        assertEquals(1, tet2027.lunarDay)
        assertEquals(1, tet2027.lunarMonth)
        assertEquals(2027, tet2027.lunarYear)
        assertEquals("Đinh Mùi", tet2027.canChiYear)
    }

    @Test
    fun `alarm scheduler picks today before 06-20 and skips disabled weekdays`() {
        // Monday 2027-01-04 06:00
        val beforeAlarm = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 4, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sameDayTrigger = AlarmScheduler.computeNextTriggerMillis(
            now = beforeAlarm,
            hour = 6,
            minute = 20,
            activeIsoDays = setOf(1, 2, 3, 4, 5)
        )
        assertNotNull(sameDayTrigger)
        val c1 = Calendar.getInstance().apply { timeInMillis = sameDayTrigger!! }
        assertEquals(4, c1.get(Calendar.DAY_OF_MONTH))
        assertEquals(6, c1.get(Calendar.HOUR_OF_DAY))
        assertEquals(20, c1.get(Calendar.MINUTE))

        // Monday 2027-01-04 07:00 with only Wed/Fri active -> picks Wednesday Jan 6
        val afterAlarm = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 4, 7, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val wedTrigger = AlarmScheduler.computeNextTriggerMillis(
            now = afterAlarm,
            hour = 6,
            minute = 20,
            activeIsoDays = setOf(3, 5)
        )
        assertNotNull(wedTrigger)
        val c2 = Calendar.getInstance().apply { timeInMillis = wedTrigger!! }
        assertEquals(6, c2.get(Calendar.DAY_OF_MONTH))

        // No active days -> null
        assertNull(AlarmScheduler.computeNextTriggerMillis(afterAlarm, 6, 20, emptySet()))
    }

    @Test
    fun `morning briefing honors section order toggles weather and supplies`() {
        val now = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 4, 6, 20, 0)
        }
        val settings = AppSettings(
            kid1Name = "Bé An",
            kid2Name = "Bé Bình",
            readTime = true,
            readGregorianDate = false,
            readLunarDate = true,
            readWeather = true,
            readKid1 = true,
            readKid2 = false,
            weatherForecastDays = 3,
            readOrder = listOf(
                BriefingSection.WEATHER,
                BriefingSection.TIME,
                BriefingSection.LUNAR_DATE,
                BriefingSection.GREGORIAN_DATE,
                BriefingSection.KID_1,
                BriefingSection.KID_2
            )
        )
        val weather = WeatherForecast(
            locationName = "Quảng Ngãi",
            latitude = 15.1214,
            longitude = 108.8044,
            currentTempC = 24.0,
            currentHumidityPercent = 80,
            currentWeatherCode = 61,
            currentWindKmh = 12.0,
            currentCloudCoverPercent = 70,
            updatedAtEpochMs = now.timeInMillis,
            days = listOf(
                DailyWeather("2027-01-04", 61, 27.0, 21.0, 75, 8.5, 2.0, 80),
                DailyWeather("2027-01-05", 2, 29.0, 22.0, 20, 0.0, 6.0, 40),
                DailyWeather("2027-01-06", 0, 30.0, 22.0, 10, 0.0, 8.0, 15)
            )
        )
        val kid1 = listOf(
            TimetableEntry(
                profileId = 1,
                dayOfWeek = 1,
                session = TimetableEntry.SESSION_MORNING,
                periodNumber = 1,
                startTime = "07:00",
                subjectName = "Toán",
                supplies = "SGK Toán, thước kẻ"
            )
        )

        val segments = MorningBriefingBuilder.buildFullBriefing(now, settings, weather, kid1, emptyList())
        assertEquals(
            listOf(
                BriefingSection.WEATHER,
                BriefingSection.TIME,
                BriefingSection.LUNAR_DATE,
                BriefingSection.KID_1
            ),
            segments.map { it.section }
        )
        assertTrue(segments[0].text.contains("Quảng Ngãi"))
        assertTrue(segments[0].text.contains("cập nhật lúc"))
        assertTrue(segments[0].text.contains("áo mưa"))
        assertTrue(segments[3].text.contains("Bé An"))
        assertTrue(segments[3].text.contains("SGK Toán, thước kẻ"))
    }
}
