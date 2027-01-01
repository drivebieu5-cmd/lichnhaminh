package com.example.data.model

/**
 * Briefing sections that can be individually toggled, reordered,
 * and assigned separate TTS voices.
 */
enum class BriefingSection(val key: String, val labelVi: String) {
    TIME("time", "Giờ hiện tại"),
    GREGORIAN_DATE("gregorian_date", "Thứ, ngày dương lịch"),
    LUNAR_DATE("lunar_date", "Ngày tháng âm lịch Việt Nam"),
    WEATHER("weather", "Dự báo thời tiết"),
    KID_1("kid_1", "Thời khóa biểu con thứ nhất"),
    KID_2("kid_2", "Thời khóa biểu con thứ hai");

    companion object {
        val defaultOrder: List<BriefingSection> = listOf(
            TIME,
            GREGORIAN_DATE,
            LUNAR_DATE,
            WEATHER,
            KID_1,
            KID_2
        )

        fun fromKey(key: String): BriefingSection? = entries.firstOrNull { it.key == key }
    }
}

enum class RepeatMode(val count: Int, val labelVi: String) {
    ONCE(1, "Đọc một lần"),
    TWICE(2, "Đọc lặp lại 2 lần"),
    THREE_TIMES(3, "Đọc lặp lại 3 lần");

    companion object {
        fun fromName(value: String?): RepeatMode =
            entries.firstOrNull { it.name == value } ?: ONCE
    }
}

data class LocationPreset(
    val name: String,
    val province: String,
    val latitude: Double,
    val longitude: Double
)

object VietnamLocations {
    val QUANG_NGAI = LocationPreset("Quảng Ngãi", "Quảng Ngãi", 15.1214, 108.8044)
    val presets: List<LocationPreset> = listOf(
        QUANG_NGAI,
        LocationPreset("Đà Nẵng", "Đà Nẵng", 16.0544, 108.2022),
        LocationPreset("TP. Hồ Chí Minh", "TP. Hồ Chí Minh", 10.8231, 106.6297),
        LocationPreset("Hà Nội", "Hà Nội", 21.0285, 105.8542),
        LocationPreset("Huế", "Thừa Thiên Huế", 16.4637, 107.5909),
        LocationPreset("Quy Nhơn", "Bình Định", 13.7830, 109.2197),
        LocationPreset("Tam Kỳ", "Quảng Nam", 15.5736, 108.4740),
        LocationPreset("Nha Trang", "Khánh Hòa", 12.2388, 109.1967),
        LocationPreset("Hội An", "Quảng Nam", 15.8801, 108.3380),
        LocationPreset("Cần Thơ", "Cần Thơ", 10.0452, 105.7469),
    )
}

data class AppSettings(
    val alarmEnabled: Boolean = true,
    val alarmHour: Int = 6,
    val alarmMinute: Int = 20,
    val alarmDaysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7), // 1 = Thứ Hai .. 7 = Chủ Nhật
    val readTime: Boolean = true,
    val readGregorianDate: Boolean = true,
    val readLunarDate: Boolean = true,
    val readWeather: Boolean = true,
    val readKid1: Boolean = true,
    val readKid2: Boolean = true,
    val readOrder: List<BriefingSection> = BriefingSection.defaultOrder,
    val weatherForecastDays: Int = 10, // 3, 5, 7, 10
    val weatherLocationName: String = VietnamLocations.QUANG_NGAI.name,
    val weatherLatitude: Double = VietnamLocations.QUANG_NGAI.latitude,
    val weatherLongitude: Double = VietnamLocations.QUANG_NGAI.longitude,
    val weatherUpdateIntervalHours: Int = 6, // 1, 3, 6, 12, 24
    val weatherWifiOnly: Boolean = true,
    val voiceNameGlobal: String = "",
    val voiceNameBySection: Map<BriefingSection, String> = emptyMap(),
    val speechRate: Float = 0.95f,
    val speechPitch: Float = 1.0f,
    val speechVolume: Float = 1.0f,
    val repeatMode: RepeatMode = RepeatMode.ONCE,
    val repeatDelaySeconds: Int = 10,
    val kid1Name: String = "Con thứ nhất",
    val kid1ClassName: String = "Lớp 1",
    val kid2Name: String = "Con thứ hai",
    val kid2ClassName: String = "Lớp 6",
    val lastAlarmFiredEpochMs: Long = 0L,
    val lastAlarmFiredNote: String = ""
) {
    fun isSectionEnabled(section: BriefingSection): Boolean = when (section) {
        BriefingSection.TIME -> readTime
        BriefingSection.GREGORIAN_DATE -> readGregorianDate
        BriefingSection.LUNAR_DATE -> readLunarDate
        BriefingSection.WEATHER -> readWeather
        BriefingSection.KID_1 -> readKid1
        BriefingSection.KID_2 -> readKid2
    }

    fun sectionDisplayLabel(section: BriefingSection): String = when (section) {
        BriefingSection.KID_1 -> "Lịch học $kid1Name"
        BriefingSection.KID_2 -> "Lịch học $kid2Name"
        else -> section.labelVi
    }

    fun effectiveVoiceFor(section: BriefingSection): String {
        val override = voiceNameBySection[section].orEmpty()
        return override.ifBlank { voiceNameGlobal }
    }
}

data class DailyWeather(
    val dateIso: String, // YYYY-MM-DD
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val rainProbabilityPercent: Int,
    val precipitationMm: Double,
    val sunshineHours: Double,
    val cloudCoverPercent: Int
)

data class WeatherForecast(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val currentTempC: Double,
    val currentHumidityPercent: Int,
    val currentWeatherCode: Int,
    val currentWindKmh: Double,
    val currentCloudCoverPercent: Int,
    val updatedAtEpochMs: Long,
    val days: List<DailyWeather>
)

data class VoiceInfo(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isNetworkConnectionRequired: Boolean,
    val quality: Int,
    val genderHint: String
)

data class LunarDateInfo(
    val solarDay: Int,
    val solarMonth: Int,
    val solarYear: Int,
    val lunarDay: Int,
    val lunarMonth: Int,
    val lunarYear: Int,
    val isLeapMonth: Boolean,
    val canChiYear: String,
    val canChiMonth: String,
    val canChiDay: String,
    val dayOfWeekLabel: String,
    val auspiciousHours: List<String>,
    val festivalNote: String? = null
)
