package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.LichNhaMinhApp
import com.example.tts.MorningBriefingService

class MorningAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_MORNING_ALARM) return

        val app = context.applicationContext as? LichNhaMinhApp
        val settings = app?.container?.settingsRepository?.current()

        // Always reschedule the next morning alarm immediately
        if (settings != null) {
            AlarmScheduler.scheduleNext(context, settings)
        }

        // Launch short-lived foreground playback service
        runCatching {
            MorningBriefingService.start(context, fromAlarm = true)
        }
    }

    companion object {
        const val ACTION_MORNING_ALARM = "com.example.action.MORNING_ALARM"
    }
}
