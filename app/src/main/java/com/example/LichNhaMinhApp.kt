package com.example

import android.app.Application
import com.example.alarm.AlarmScheduler
import com.example.alarm.NotificationHelper
import com.example.weather.WeatherWorkScheduler

class LichNhaMinhApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        val settings = container.settingsRepository.current()
        AlarmScheduler.scheduleNext(this, settings)
        // Safely defer/skip if WorkManager provider isn't initialized yet (e.g., unit test runner)
        runCatching { WeatherWorkScheduler.schedule(this, settings) }
    }
}
