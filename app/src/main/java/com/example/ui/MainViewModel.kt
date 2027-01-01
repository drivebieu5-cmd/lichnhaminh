package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LichNhaMinhApp
import com.example.alarm.AlarmScheduler
import com.example.calendar.VietnameseLunarCalendar
import com.example.data.db.TimetableEntry
import com.example.data.model.AppSettings
import com.example.data.model.BriefingSection
import com.example.data.model.LocationPreset
import com.example.data.model.RepeatMode
import com.example.data.model.VoiceInfo
import com.example.data.model.WeatherForecast
import com.example.tts.MorningBriefingBuilder
import com.example.weather.WeatherFetchResult
import com.example.weather.WeatherWorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AppTab(val labelVi: String) {
    OVERVIEW("Hôm nay"),
    WEATHER("Thời tiết"),
    LUNAR("Lịch âm"),
    TIMETABLE("Lịch học"),
    SETTINGS("Cài đặt")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LichNhaMinhApp
    private val container = app.container

    val settings: StateFlow<AppSettings> = container.settingsRepository.settings
    val weather: StateFlow<WeatherForecast?> = container.weatherRepository.cachedForecast
    val allTimetableEntries: StateFlow<List<TimetableEntry>> =
        container.timetableRepository.allEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val isSpeaking: StateFlow<Boolean> = container.ttsManager.isSpeaking
    val vietnameseVoices: StateFlow<List<VoiceInfo>> = container.ttsManager.vietnameseVoices
    val hasVietnameseVoice: StateFlow<Boolean> = container.ttsManager.hasVietnameseVoice
    val activeEnginePackage: StateFlow<String> = container.ttsManager.activeEnginePackage
    val installedEngines: StateFlow<List<Pair<String, String>>> = container.ttsManager.installedEngines
    val ttsStatusMessage: StateFlow<String> = container.ttsManager.statusMessage

    private val _selectedTab = MutableStateFlow(AppTab.OVERVIEW)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _isRefreshingWeather = MutableStateFlow(false)
    val isRefreshingWeather: StateFlow<Boolean> = _isRefreshingWeather.asStateFlow()

    private val _weatherMessage = MutableStateFlow<String?>(null)
    val weatherMessage: StateFlow<String?> = _weatherMessage.asStateFlow()

    private val _locationSearchResults = MutableStateFlow<List<LocationPreset>>(emptyList())
    val locationSearchResults: StateFlow<List<LocationPreset>> = _locationSearchResults.asStateFlow()

    private val _isSearchingLocation = MutableStateFlow(false)
    val isSearchingLocation: StateFlow<Boolean> = _isSearchingLocation.asStateFlow()

    private val _nextAlarmMillis = MutableStateFlow<Long?>(null)
    val nextAlarmMillis: StateFlow<Long?> = _nextAlarmMillis.asStateFlow()

    private val _uiNotice = MutableStateFlow<String?>(null)
    val uiNotice: StateFlow<String?> = _uiNotice.asStateFlow()

    init {
        viewModelScope.launch {
            container.ttsManager.ensureInitialized()
        }
        refreshNextAlarmPreview()
        // Auto-fetch once on launch if cache is empty or older than configured interval
        val currentSettings = settings.value
        val cached = weather.value
        val maxAgeMs = currentSettings.weatherUpdateIntervalHours * 3600_000L
        if (cached == null || System.currentTimeMillis() - cached.updatedAtEpochMs > maxAgeMs) {
            refreshWeather(ignoreWifiConstraint = false)
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun clearUiNotice() {
        _uiNotice.value = null
    }

    fun clearWeatherMessage() {
        _weatherMessage.value = null
    }

    fun refreshVoices() {
        container.ttsManager.refreshVoices()
    }

    fun refreshNextAlarmPreview() {
        _nextAlarmMillis.value = AlarmScheduler.computeNextTriggerMillis(
            now = Calendar.getInstance(),
            hour = settings.value.alarmHour,
            minute = settings.value.alarmMinute,
            activeIsoDays = settings.value.alarmDaysOfWeek
        ).takeIf { settings.value.alarmEnabled }
    }

    private fun updateSettingsAndReschedule(
        rescheduleAlarm: Boolean = false,
        rescheduleWeather: Boolean = false,
        transform: (AppSettings) -> AppSettings
    ) {
        val updated = container.settingsRepository.update(transform)
        if (rescheduleAlarm) {
            _nextAlarmMillis.value = AlarmScheduler.scheduleNext(app, updated)
        }
        if (rescheduleWeather) {
            WeatherWorkScheduler.schedule(app, updated)
        }
    }

    fun setAlarmEnabled(enabled: Boolean) {
        updateSettingsAndReschedule(rescheduleAlarm = true) { it.copy(alarmEnabled = enabled) }
        _uiNotice.value = if (enabled) "Đã bật tự động đọc buổi sáng." else "Đã tắt lịch đọc tự động."
    }

    fun setAlarmTime(hour: Int, minute: Int) {
        updateSettingsAndReschedule(rescheduleAlarm = true) {
            it.copy(alarmHour = hour.coerceIn(0, 23), alarmMinute = minute.coerceIn(0, 59))
        }
        val formatted = "%02d:%02d".format(hour, minute)
        _uiNotice.value = "Đã đặt giờ đọc buổi sáng lúc $formatted."
    }

    fun toggleAlarmDay(isoDay: Int) {
        updateSettingsAndReschedule(rescheduleAlarm = true) { current ->
            val next = current.alarmDaysOfWeek.toMutableSet()
            if (isoDay in next && next.size > 1) {
                next.remove(isoDay)
            } else {
                next.add(isoDay)
            }
            current.copy(alarmDaysOfWeek = next)
        }
    }

    fun setSectionEnabled(section: BriefingSection, enabled: Boolean) {
        updateSettingsAndReschedule { current ->
            when (section) {
                BriefingSection.TIME -> current.copy(readTime = enabled)
                BriefingSection.GREGORIAN_DATE -> current.copy(readGregorianDate = enabled)
                BriefingSection.LUNAR_DATE -> current.copy(readLunarDate = enabled)
                BriefingSection.WEATHER -> current.copy(readWeather = enabled)
                BriefingSection.KID_1 -> current.copy(readKid1 = enabled)
                BriefingSection.KID_2 -> current.copy(readKid2 = enabled)
            }
        }
    }

    fun moveSectionOrder(section: BriefingSection, moveUp: Boolean) {
        updateSettingsAndReschedule { current ->
            val list = current.readOrder.toMutableList()
            val idx = list.indexOf(section)
            if (idx < 0) return@updateSettingsAndReschedule current
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (targetIdx !in list.indices) return@updateSettingsAndReschedule current
            list[idx] = list[targetIdx]
            list[targetIdx] = section
            current.copy(readOrder = list)
        }
    }

    fun setWeatherForecastDays(days: Int) {
        updateSettingsAndReschedule { it.copy(weatherForecastDays = days) }
    }

    fun setWeatherIntervalHours(hours: Int) {
        updateSettingsAndReschedule(rescheduleWeather = true) {
            it.copy(weatherUpdateIntervalHours = hours)
        }
        _uiNotice.value = "Sẽ cập nhật thời tiết mỗi $hours giờ khi đủ điều kiện mạng."
    }

    fun setWeatherWifiOnly(wifiOnly: Boolean) {
        updateSettingsAndReschedule(rescheduleWeather = true) {
            it.copy(weatherWifiOnly = wifiOnly)
        }
    }

    fun selectLocation(preset: LocationPreset) {
        updateSettingsAndReschedule(rescheduleWeather = true) {
            it.copy(
                weatherLocationName = preset.name,
                weatherLatitude = preset.latitude,
                weatherLongitude = preset.longitude
            )
        }
        _locationSearchResults.value = emptyList()
        _uiNotice.value = "Đã đổi địa điểm thời tiết sang ${preset.name}."
        refreshWeather(ignoreWifiConstraint = true)
    }

    fun searchLocation(query: String) {
        viewModelScope.launch {
            _isSearchingLocation.value = true
            val result = container.weatherRepository.searchLocations(query)
            result.onSuccess { list ->
                _locationSearchResults.value = list
                if (list.isEmpty()) {
                    _weatherMessage.value = "Không tìm thấy địa điểm \"$query\"."
                }
            }.onFailure { err ->
                _weatherMessage.value = err.localizedMessage ?: "Không tìm được địa điểm."
            }
            _isSearchingLocation.value = false
        }
    }

    fun clearLocationSearchResults() {
        _locationSearchResults.value = emptyList()
    }

    fun refreshWeather(ignoreWifiConstraint: Boolean = true) {
        if (_isRefreshingWeather.value) return
        val s = settings.value
        viewModelScope.launch {
            _isRefreshingWeather.value = true
            _weatherMessage.value = null
            when (val res = container.weatherRepository.refreshWeather(
                locationName = s.weatherLocationName,
                latitude = s.weatherLatitude,
                longitude = s.weatherLongitude,
                wifiOnly = s.weatherWifiOnly,
                ignoreWifiConstraint = ignoreWifiConstraint
            )) {
                is WeatherFetchResult.Success -> {
                    _weatherMessage.value = "Đã cập nhật thời tiết ${res.forecast.locationName}."
                }
                is WeatherFetchResult.Skipped -> {
                    _weatherMessage.value = res.reasonVi
                }
                is WeatherFetchResult.Error -> {
                    _weatherMessage.value = res.messageVi
                }
            }
            _isRefreshingWeather.value = false
        }
    }

    fun setGlobalVoice(voiceName: String) {
        updateSettingsAndReschedule { it.copy(voiceNameGlobal = voiceName) }
    }

    fun setSectionVoice(section: BriefingSection, voiceName: String) {
        updateSettingsAndReschedule { current ->
            val map = current.voiceNameBySection.toMutableMap()
            if (voiceName.isBlank()) {
                map.remove(section)
            } else {
                map[section] = voiceName
            }
            current.copy(voiceNameBySection = map)
        }
    }

    fun setSpeechRate(rate: Float) {
        updateSettingsAndReschedule { it.copy(speechRate = rate.coerceIn(0.6f, 1.6f)) }
    }

    fun setSpeechPitch(pitch: Float) {
        updateSettingsAndReschedule { it.copy(speechPitch = pitch.coerceIn(0.6f, 1.5f)) }
    }

    fun setSpeechVolume(volume: Float) {
        updateSettingsAndReschedule { it.copy(speechVolume = volume.coerceIn(0.2f, 1.0f)) }
    }

    fun setRepeatMode(mode: RepeatMode) {
        updateSettingsAndReschedule { it.copy(repeatMode = mode) }
    }

    fun setRepeatDelaySeconds(seconds: Int) {
        updateSettingsAndReschedule { it.copy(repeatDelaySeconds = seconds.coerceIn(5, 60)) }
    }

    fun updateKidProfile(profileId: Int, name: String, className: String) {
        val cleanName = name.trim().ifBlank { if (profileId == 1) "Con thứ nhất" else "Con thứ hai" }
        val cleanClass = className.trim()
        updateSettingsAndReschedule { current ->
            if (profileId == 1) {
                current.copy(kid1Name = cleanName, kid1ClassName = cleanClass)
            } else {
                current.copy(kid2Name = cleanName, kid2ClassName = cleanClass)
            }
        }
        _uiNotice.value = "Đã lưu thông tin $cleanName."
    }

    fun saveTimetableEntry(entry: TimetableEntry) {
        viewModelScope.launch {
            container.timetableRepository.save(entry)
            _uiNotice.value = if (entry.id == 0L) "Đã thêm môn ${entry.subjectName}." else "Đã cập nhật môn ${entry.subjectName}."
        }
    }

    fun deleteTimetableEntry(entry: TimetableEntry) {
        viewModelScope.launch {
            container.timetableRepository.delete(entry)
            _uiNotice.value = "Đã xóa môn ${entry.subjectName}."
        }
    }

    fun readFullBriefingNow() {
        viewModelScope.launch {
            val s = settings.value
            val now = Calendar.getInstance()
            val isoDay = VietnameseLunarCalendar.toIsoDayOfWeek(now.get(Calendar.DAY_OF_WEEK))
            val kid1 = container.timetableRepository.getForProfileAndDay(1, isoDay)
            val kid2 = container.timetableRepository.getForProfileAndDay(2, isoDay)
            val segments = MorningBriefingBuilder.buildFullBriefing(
                now = now,
                settings = s,
                weather = weather.value,
                kid1Today = kid1,
                kid2Today = kid2
            )
            container.ttsManager.speakBriefing(segments, s)
        }
    }

    fun readTestSample() {
        val s = settings.value
        val sample = "Chào buổi sáng gia đình mình. Đây là giọng đọc thử của ứng dụng Lịch Nhà Mình. " +
            "Hôm nay trời Quảng Ngãi nắng nhẹ, chúc cả nhà một ngày vui vẻ và các con học giỏi."
        container.ttsManager.speakSingle(sample, s)
    }

    fun previewVoice(voiceName: String) {
        val s = settings.value
        val sample = "Xin chào gia đình mình, đây là bản nghe thử giọng đọc tiếng Việt trên điện thoại của bạn."
        container.ttsManager.previewVoice(
            voiceName = voiceName,
            sampleText = sample,
            rate = s.speechRate,
            pitch = s.speechPitch,
            volume = s.speechVolume
        )
    }

    fun readKidScheduleToday(profileId: Int, isoDayOverride: Int? = null) {
        viewModelScope.launch {
            val s = settings.value
            val isoDay = isoDayOverride ?: VietnameseLunarCalendar.toIsoDayOfWeek(
                Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            )
            val entries = container.timetableRepository.getForProfileAndDay(profileId, isoDay)
            val name = if (profileId == 1) s.kid1Name else s.kid2Name
            val section = if (profileId == 1) BriefingSection.KID_1 else BriefingSection.KID_2
            val text = MorningBriefingBuilder.buildKidScheduleText(name, entries)
            container.ttsManager.speakSingle(text, s, section)
        }
    }

    fun readBothKidsSchedulesToday(isoDayOverride: Int? = null) {
        viewModelScope.launch {
            val s = settings.value
            val isoDay = isoDayOverride ?: VietnameseLunarCalendar.toIsoDayOfWeek(
                Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            )
            val kid1 = container.timetableRepository.getForProfileAndDay(1, isoDay)
            val kid2 = container.timetableRepository.getForProfileAndDay(2, isoDay)
            val segments = listOf(
                com.example.tts.BriefingSegment(
                    BriefingSection.KID_1,
                    MorningBriefingBuilder.buildKidScheduleText(s.kid1Name, kid1)
                ),
                com.example.tts.BriefingSegment(
                    BriefingSection.KID_2,
                    MorningBriefingBuilder.buildKidScheduleText(s.kid2Name, kid2)
                )
            )
            container.ttsManager.speakBriefing(segments, s.copy(repeatMode = RepeatMode.ONCE))
        }
    }

    fun stopSpeaking() {
        container.ttsManager.stop()
    }
}
