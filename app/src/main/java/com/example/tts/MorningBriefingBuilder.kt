package com.example.tts

import com.example.calendar.VietnameseLunarCalendar
import com.example.data.db.TimetableEntry
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.DailyWeather
import com.example.data.model.WeatherForecast
import com.example.weather.WeatherDescriptions
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class BriefingSegment(
    val section: BriefingSection,
    val text: String
)

object MorningBriefingBuilder {
    fun buildFullBriefing(
        now: Calendar,
        settings: AppSettings,
        weather: WeatherForecast?,
        kid1Today: List<TimetableEntry>,
        kid2Today: List<TimetableEntry>
    ): List<BriefingSegment> {
        val segments = mutableListOf<BriefingSegment>()

        settings.readOrder.forEach { section ->
            if (!settings.isSectionEnabled(section)) return@forEach
            val text = when (section) {
                BriefingSection.TIME -> buildTimeText(now)
                BriefingSection.GREGORIAN_DATE -> buildGregorianDateText(now)
                BriefingSection.LUNAR_DATE -> buildLunarDateText(now)
                BriefingSection.WEATHER -> buildWeatherText(settings, weather)
                BriefingSection.KID_1 -> buildKidScheduleText(settings.kid1Name, kid1Today)
                BriefingSection.KID_2 -> buildKidScheduleText(settings.kid2Name, kid2Today)
            }
            if (text.isNotBlank()) {
                segments.add(BriefingSegment(section, text))
            }
        }

        if (segments.isEmpty()) {
            segments.add(
                BriefingSegment(
                    BriefingSection.TIME,
                    "Chưa có mục nào được bật để đọc. Vui lòng vào Cài đặt để chọn nội dung."
                )
            )
        }
        return segments
    }

    fun buildTimeText(now: Calendar): String {
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val minute = now.get(Calendar.MINUTE)
        return if (minute == 0) {
            "Bây giờ là $hour giờ đúng."
        } else {
            "Bây giờ là $hour giờ $minute phút."
        }
    }

    fun buildGregorianDateText(now: Calendar): String {
        val dayOfWeek = VietnameseLunarCalendar.dayOfWeekName(now.get(Calendar.DAY_OF_WEEK))
        val day = now.get(Calendar.DAY_OF_MONTH)
        val month = now.get(Calendar.MONTH) + 1
        val year = now.get(Calendar.YEAR)
        return "Hôm nay là $dayOfWeek, ngày $day tháng $month năm $year dương lịch."
    }

    fun buildLunarDateText(now: Calendar): String {
        val lunar = VietnameseLunarCalendar.getInfo(now)
        val leapText = if (lunar.isLeapMonth) " nhuận" else ""
        val festival = if (!lunar.festivalNote.isNullOrBlank()) " Hôm nay là ${lunar.festivalNote}." else ""
        return "Nhằm ngày ${lunar.lunarDay} tháng ${lunar.lunarMonth}$leapText âm lịch, " +
            "năm ${lunar.canChiYear}, ngày ${lunar.canChiDay}.$festival"
    }

    fun buildWeatherText(settings: AppSettings, forecast: WeatherForecast?): String {
        if (forecast == null || forecast.days.isEmpty()) {
            return "Chưa có dữ liệu thời tiết cho ${settings.weatherLocationName}. " +
                "Khi có Internet, ứng dụng sẽ tự động cập nhật."
        }

        val updatedStr = formatUpdatedTimestamp(forecast.updatedAtEpochMs)
        val today = forecast.days.first()
        val todayDesc = WeatherDescriptions.describe(today.weatherCode)
        val maxT = today.tempMaxC.roundToInt()
        val minT = today.tempMinC.roundToInt()
        val currentT = forecast.currentTempC.roundToInt()
        val rainProb = today.rainProbabilityPercent
        val cloud = today.cloudCoverPercent
        val sunHrs = today.sunshineHours

        val sb = StringBuilder()
        sb.append("Dự báo thời tiết ${forecast.locationName}, cập nhật lúc $updatedStr. ")
        sb.append("Hiện tại khoảng $currentT độ C. ")
        sb.append("Hôm nay: $todayDesc, cao nhất $maxT độ, thấp nhất $minT độ, ")
        sb.append("khả năng mưa $rainProb phần trăm, độ che phủ mây $cloud phần trăm")
        if (sunHrs >= 0.5) {
            sb.append(", có khoảng ${formatOneDecimal(sunHrs)} giờ nắng")
        }
        sb.append(". ")
        sb.append(WeatherDescriptions.adviceForToday(today))

        val daysToRead = settings.weatherForecastDays.coerceIn(1, forecast.days.size)
        if (daysToRead > 1) {
            sb.append(" Trong ${daysToRead} ngày tới: ")
            val summary = summarizeUpcomingDays(forecast.days.take(daysToRead), daysToRead)
            sb.append(summary)
        }
        return sb.toString()
    }

    private fun summarizeUpcomingDays(days: List<DailyWeather>, totalCount: Int): String {
        if (days.size <= 1) return ""
        val upcoming = days.drop(1)
        val sb = StringBuilder()
        if (totalCount <= 3) {
            upcoming.forEachIndexed { idx, d ->
                val label = if (idx == 0) "Ngày mai" else "Ngày kia"
                sb.append(
                    "$label ${WeatherDescriptions.describe(d.weatherCode).lowercase()}, " +
                        "${d.tempMinC.roundToInt()} đến ${d.tempMaxC.roundToInt()} độ, mưa ${d.rainProbabilityPercent}%. "
                )
            }
        } else {
            val tomorrow = upcoming.first()
            sb.append(
                "Ngày mai ${WeatherDescriptions.describe(tomorrow.weatherCode).lowercase()}, " +
                    "${tomorrow.tempMinC.roundToInt()} đến ${tomorrow.tempMaxC.roundToInt()} độ, " +
                    "khả năng mưa ${tomorrow.rainProbabilityPercent} phần trăm. "
            )
            val maxAll = upcoming.maxOf { it.tempMaxC }.roundToInt()
            val minAll = upcoming.minOf { it.tempMinC }.roundToInt()
            val rainyDays = upcoming.count { it.rainProbabilityPercent >= 45 || WeatherDescriptions.isRainy(it.weatherCode) }
            sb.append(
                "Nhiệt độ $totalCount ngày tới dao động từ $minAll đến $maxAll độ C, " +
                    if (rainyDays > 0) "có $rainyDays ngày có khả năng mưa." else "nhìn chung ít mưa."
            )
        }
        return sb.toString()
    }

    fun buildKidScheduleText(kidName: String, entries: List<TimetableEntry>): String {
        if (entries.isEmpty()) {
            return "$kidName hôm nay chưa có môn học nào trong thời khóa biểu."
        }
        val morning = entries.filter { it.session == TimetableEntry.SESSION_MORNING }
        val afternoon = entries.filter { it.session == TimetableEntry.SESSION_AFTERNOON }

        val sb = StringBuilder()
        sb.append("Thời khóa biểu hôm nay của $kidName. ")
        if (morning.isNotEmpty()) {
            sb.append("Buổi sáng gồm: ")
            sb.append(formatSessionEntries(morning))
        }
        if (afternoon.isNotEmpty()) {
            sb.append("Buổi chiều gồm: ")
            sb.append(formatSessionEntries(afternoon))
        }

        val suppliesList = entries
            .map { it.supplies.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        if (suppliesList.isNotEmpty()) {
            sb.append("Nhớ mang theo sách vở và dụng cụ: ${suppliesList.joinToString(", ")}.")
        }
        return sb.toString()
    }

    private fun formatSessionEntries(entries: List<TimetableEntry>): String {
        return entries.joinToString(separator = "; ", postfix = ". ") { e ->
            val timePart = if (e.startTime.isNotBlank()) " lúc ${e.startTime}" else ""
            "tiết ${e.periodNumber}$timePart môn ${e.subjectName}"
        }
    }

    fun formatUpdatedTimestamp(epochMs: Long): String {
        if (epochMs <= 0L) return "chưa rõ thời điểm"
        val fmt = SimpleDateFormat("HH:mm 'ngày' dd/MM", Locale("vi", "VN"))
        return fmt.format(Date(epochMs))
    }

    private fun formatOneDecimal(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString().replace('.', ',')
    }
}
