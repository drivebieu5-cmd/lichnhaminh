package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.RepeatMode
import com.example.data.model.VietnamLocations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, synchronous-safe local settings store using SharedPreferences.
 * Ideal for BroadcastReceiver / BootReceiver on low-RAM devices without keeping services alive.
 */
class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun current(): AppSettings = loadFromPrefs().also {
        if (_settings.value != it) _settings.value = it
    }

    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        val next = transform(loadFromPrefs())
        saveToPrefs(next)
        _settings.value = next
        return next
    }

    fun recordAlarmFired(note: String) {
        update {
            it.copy(
                lastAlarmFiredEpochMs = System.currentTimeMillis(),
                lastAlarmFiredNote = note
            )
        }
    }

    private fun loadFromPrefs(): AppSettings {
        val daysStr = prefs.getString(KEY_ALARM_DAYS, "1,2,3,4,5,6,7") ?: "1,2,3,4,5,6,7"
        val days = daysStr.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
            .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }

        val orderStr = prefs.getString(KEY_READ_ORDER, null)
        val parsedOrder = orderStr
            ?.split(",")
            ?.mapNotNull { BriefingSection.fromKey(it.trim()) }
            ?.distinct()
            .orEmpty()
        val fullOrder = if (parsedOrder.isEmpty()) {
            BriefingSection.defaultOrder
        } else {
            parsedOrder + BriefingSection.defaultOrder.filter { it !in parsedOrder }
        }

        val voiceMap = mutableMapOf<BriefingSection, String>()
        BriefingSection.entries.forEach { section ->
            val v = prefs.getString(KEY_VOICE_SECTION_PREFIX + section.key, "").orEmpty()
            if (v.isNotBlank()) voiceMap[section] = v
        }

        val lat = prefs.getString(KEY_WEATHER_LAT, null)?.toDoubleOrNull()
            ?: VietnamLocations.QUANG_NGAI.latitude
        val lon = prefs.getString(KEY_WEATHER_LON, null)?.toDoubleOrNull()
            ?: VietnamLocations.QUANG_NGAI.longitude

        return AppSettings(
            alarmEnabled = prefs.getBoolean(KEY_ALARM_ENABLED, true),
            alarmHour = prefs.getInt(KEY_ALARM_HOUR, 6).coerceIn(0, 23),
            alarmMinute = prefs.getInt(KEY_ALARM_MINUTE, 20).coerceIn(0, 59),
            alarmDaysOfWeek = days,
            readTime = prefs.getBoolean(KEY_READ_TIME, true),
            readGregorianDate = prefs.getBoolean(KEY_READ_GREGORIAN, true),
            readLunarDate = prefs.getBoolean(KEY_READ_LUNAR, true),
            readWeather = prefs.getBoolean(KEY_READ_WEATHER, true),
            readKid1 = prefs.getBoolean(KEY_READ_KID_1, true),
            readKid2 = prefs.getBoolean(KEY_READ_KID_2, true),
            readOrder = fullOrder,
            weatherForecastDays = prefs.getInt(KEY_WEATHER_DAYS, 10)
                .let { if (it in listOf(3, 5, 7, 10)) it else 10 },
            weatherLocationName = prefs.getString(KEY_WEATHER_LOCATION, VietnamLocations.QUANG_NGAI.name)
                ?.ifBlank { VietnamLocations.QUANG_NGAI.name }
                ?: VietnamLocations.QUANG_NGAI.name,
            weatherLatitude = lat,
            weatherLongitude = lon,
            weatherUpdateIntervalHours = prefs.getInt(KEY_WEATHER_INTERVAL_HOURS, 6)
                .let { if (it in listOf(1, 3, 6, 12, 24)) it else 6 },
            weatherWifiOnly = prefs.getBoolean(KEY_WEATHER_WIFI_ONLY, true),
            voiceNameGlobal = prefs.getString(KEY_VOICE_GLOBAL, "").orEmpty(),
            voiceNameBySection = voiceMap,
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 0.95f).coerceIn(0.6f, 1.6f),
            speechPitch = prefs.getFloat(KEY_SPEECH_PITCH, 1.0f).coerceIn(0.6f, 1.5f),
            speechVolume = prefs.getFloat(KEY_SPEECH_VOLUME, 1.0f).coerceIn(0.2f, 1.0f),
            repeatMode = RepeatMode.fromName(prefs.getString(KEY_REPEAT_MODE, RepeatMode.ONCE.name)),
            repeatDelaySeconds = prefs.getInt(KEY_REPEAT_DELAY, 10).coerceIn(5, 60),
            kid1Name = prefs.getString(KEY_KID1_NAME, "Con thứ nhất")
                ?.ifBlank { "Con thứ nhất" } ?: "Con thứ nhất",
            kid1ClassName = prefs.getString(KEY_KID1_CLASS, "Lớp 1").orEmpty(),
            kid2Name = prefs.getString(KEY_KID2_NAME, "Con thứ hai")
                ?.ifBlank { "Con thứ hai" } ?: "Con thứ hai",
            kid2ClassName = prefs.getString(KEY_KID2_CLASS, "Lớp 6").orEmpty(),
            lastAlarmFiredEpochMs = prefs.getLong(KEY_LAST_FIRED_MS, 0L),
            lastAlarmFiredNote = prefs.getString(KEY_LAST_FIRED_NOTE, "").orEmpty(),
        )
    }

    private fun saveToPrefs(settings: AppSettings) {
        prefs.edit().apply {
            putBoolean(KEY_ALARM_ENABLED, settings.alarmEnabled)
            putInt(KEY_ALARM_HOUR, settings.alarmHour)
            putInt(KEY_ALARM_MINUTE, settings.alarmMinute)
            putString(KEY_ALARM_DAYS, settings.alarmDaysOfWeek.sorted().joinToString(","))
            putBoolean(KEY_READ_TIME, settings.readTime)
            putBoolean(KEY_READ_GREGORIAN, settings.readGregorianDate)
            putBoolean(KEY_READ_LUNAR, settings.readLunarDate)
            putBoolean(KEY_READ_WEATHER, settings.readWeather)
            putBoolean(KEY_READ_KID_1, settings.readKid1)
            putBoolean(KEY_READ_KID_2, settings.readKid2)
            putString(KEY_READ_ORDER, settings.readOrder.joinToString(",") { it.key })
            putInt(KEY_WEATHER_DAYS, settings.weatherForecastDays)
            putString(KEY_WEATHER_LOCATION, settings.weatherLocationName)
            putString(KEY_WEATHER_LAT, settings.weatherLatitude.toString())
            putString(KEY_WEATHER_LON, settings.weatherLongitude.toString())
            putInt(KEY_WEATHER_INTERVAL_HOURS, settings.weatherUpdateIntervalHours)
            putBoolean(KEY_WEATHER_WIFI_ONLY, settings.weatherWifiOnly)
            putString(KEY_VOICE_GLOBAL, settings.voiceNameGlobal)
            BriefingSection.entries.forEach { section ->
                putString(
                    KEY_VOICE_SECTION_PREFIX + section.key,
                    settings.voiceNameBySection[section].orEmpty()
                )
            }
            putFloat(KEY_SPEECH_RATE, settings.speechRate)
            putFloat(KEY_SPEECH_PITCH, settings.speechPitch)
            putFloat(KEY_SPEECH_VOLUME, settings.speechVolume)
            putString(KEY_REPEAT_MODE, settings.repeatMode.name)
            putInt(KEY_REPEAT_DELAY, settings.repeatDelaySeconds)
            putString(KEY_KID1_NAME, settings.kid1Name)
            putString(KEY_KID1_CLASS, settings.kid1ClassName)
            putString(KEY_KID2_NAME, settings.kid2Name)
            putString(KEY_KID2_CLASS, settings.kid2ClassName)
            putLong(KEY_LAST_FIRED_MS, settings.lastAlarmFiredEpochMs)
            putString(KEY_LAST_FIRED_NOTE, settings.lastAlarmFiredNote)
            apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "lich_nha_minh_settings"
        private const val KEY_ALARM_ENABLED = "alarm_enabled"
        private const val KEY_ALARM_HOUR = "alarm_hour"
        private const val KEY_ALARM_MINUTE = "alarm_minute"
        private const val KEY_ALARM_DAYS = "alarm_days"
        private const val KEY_READ_TIME = "read_time"
        private const val KEY_READ_GREGORIAN = "read_gregorian"
        private const val KEY_READ_LUNAR = "read_lunar"
        private const val KEY_READ_WEATHER = "read_weather"
        private const val KEY_READ_KID_1 = "read_kid_1"
        private const val KEY_READ_KID_2 = "read_kid_2"
        private const val KEY_READ_ORDER = "read_order"
        private const val KEY_WEATHER_DAYS = "weather_days"
        private const val KEY_WEATHER_LOCATION = "weather_location"
        private const val KEY_WEATHER_LAT = "weather_lat"
        private const val KEY_WEATHER_LON = "weather_lon"
        private const val KEY_WEATHER_INTERVAL_HOURS = "weather_interval_hours"
        private const val KEY_WEATHER_WIFI_ONLY = "weather_wifi_only"
        private const val KEY_VOICE_GLOBAL = "voice_global"
        private const val KEY_VOICE_SECTION_PREFIX = "voice_section_"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_SPEECH_VOLUME = "speech_volume"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_REPEAT_DELAY = "repeat_delay"
        private const val KEY_KID1_NAME = "kid1_name"
        private const val KEY_KID1_CLASS = "kid1_class"
        private const val KEY_KID2_NAME = "kid2_name"
        private const val KEY_KID2_CLASS = "kid2_class"
        private const val KEY_LAST_FIRED_MS = "last_fired_ms"
        private const val KEY_LAST_FIRED_NOTE = "last_fired_note"
    }
}
