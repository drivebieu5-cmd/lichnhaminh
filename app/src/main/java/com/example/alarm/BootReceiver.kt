package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.LichNhaMinhApp
import com.example.weather.WeatherWorkScheduler

/**
 * Restores the morning briefing alarm and periodic weather refresh after device reboot,
 * clock/timezone changes, or app update.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val app = context.applicationContext as? LichNhaMinhApp ?: return
        val settings = app.container.settingsRepository.current()
        AlarmScheduler.scheduleNext(context, settings)
        WeatherWorkScheduler.schedule(context, settings)
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
