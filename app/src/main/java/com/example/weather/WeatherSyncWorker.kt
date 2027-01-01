package com.example.weather

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.LichNhaMinhApp
import com.example.data.model.AppSettings
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? LichNhaMinhApp ?: return Result.success()
        val settings = app.container.settingsRepository.current()
        val outcome = app.container.weatherRepository.refreshWeather(
            locationName = settings.weatherLocationName,
            latitude = settings.weatherLatitude,
            longitude = settings.weatherLongitude,
            wifiOnly = settings.weatherWifiOnly
        )
        return when (outcome) {
            is WeatherFetchResult.Success -> Result.success()
            is WeatherFetchResult.Skipped -> Result.success()
            is WeatherFetchResult.Error -> Result.retry()
        }
    }
}

object WeatherWorkScheduler {
    private const val WORK_NAME = "lich_nha_minh_weather_sync"

    fun schedule(context: Context, settings: AppSettings) {
        val intervalHours = settings.weatherUpdateIntervalHours.coerceIn(1, 24).toLong()
        val networkType = if (settings.weatherWifiOnly) {
            NetworkType.UNMETERED
        } else {
            NetworkType.CONNECTED
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(intervalHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
