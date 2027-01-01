package com.example

import android.content.Context
import com.example.data.db.AppDatabase
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TimetableRepository
import com.example.tts.VietnameseTtsManager
import com.example.weather.WeatherRepository

/**
 * Manual lightweight dependency container (avoids Hilt/Dagger overhead and keeps APK tiny).
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val timetableRepository: TimetableRepository by lazy { TimetableRepository(database.timetableDao()) }
    val weatherRepository: WeatherRepository by lazy { WeatherRepository(appContext) }
    val ttsManager: VietnameseTtsManager by lazy { VietnameseTtsManager(appContext) }
}
