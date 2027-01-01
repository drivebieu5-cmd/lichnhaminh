package com.example.tts

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.LichNhaMinhApp
import com.example.alarm.NotificationHelper
import com.example.calendar.VietnameseLunarCalendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar

/**
 * Short-lived foreground service that runs ONLY while speaking the morning briefing (~30-60s)
 * and stops itself immediately afterwards. Guarantees full playback even when the screen is off
 * on Xiaomi Mi 8 SE / Mi 12X (MIUI / HyperOS) without keeping any persistent background process alive.
 */
class MorningBriefingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSpeakingAndSelf()
            return START_NOT_STICKY
        }

        val isScheduled = intent?.getBooleanExtra(EXTRA_FROM_ALARM, false) ?: false
        val subtitle = if (isScheduled) {
            "Đang phát bản tin sáng tự động..."
        } else {
            "Đang đọc bản tin gia đình..."
        }

        val notification = NotificationHelper.buildPlaybackNotification(this, subtitle)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationHelper.NOTIFICATION_ID_PLAYBACK,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NotificationHelper.NOTIFICATION_ID_PLAYBACK, notification)
            }
        } catch (_: Exception) {
            // If foreground start is restricted, stop safely rather than crashing
            stopSelf(startId)
            return START_NOT_STICKY
        }

        activeJob?.cancel()
        activeJob = serviceScope.launch {
            acquireShortWakeLock()
            try {
                val container = (application as LichNhaMinhApp).container
                val settings = container.settingsRepository.current()

                // Try a fast weather refresh (max 6s) only if network policy allows
                if (settings.readWeather) {
                    withTimeoutOrNull(6_000L) {
                        container.weatherRepository.refreshWeather(
                            locationName = settings.weatherLocationName,
                            latitude = settings.weatherLatitude,
                            longitude = settings.weatherLongitude,
                            wifiOnly = settings.weatherWifiOnly
                        )
                    }
                }

                val now = Calendar.getInstance()
                val isoDay = VietnameseLunarCalendar.toIsoDayOfWeek(now.get(Calendar.DAY_OF_WEEK))
                val kid1Today = container.timetableRepository.getForProfileAndDay(1, isoDay)
                val kid2Today = container.timetableRepository.getForProfileAndDay(2, isoDay)
                val weather = container.weatherRepository.getCached()

                val segments = MorningBriefingBuilder.buildFullBriefing(
                    now = now,
                    settings = settings,
                    weather = weather,
                    kid1Today = kid1Today,
                    kid2Today = kid2Today
                )

                if (isScheduled) {
                    container.settingsRepository.recordAlarmFired(
                        "Đã đọc lúc ${MorningBriefingBuilder.formatUpdatedTimestamp(System.currentTimeMillis())}"
                    )
                }

                container.ttsManager.speakBriefingAndWait(segments, settings)
            } finally {
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    private fun stopSpeakingAndSelf() {
        activeJob?.cancel()
        (application as? LichNhaMinhApp)?.container?.ttsManager?.stop()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireShortWakeLock() {
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LichNhaMinh:MorningBriefing").apply {
            setReferenceCounted(false)
            // Hard cap of 3 minutes so battery can never drain if anything hangs
            acquire(3 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.example.action.PLAY_BRIEFING"
        const val ACTION_STOP = "com.example.action.STOP_BRIEFING"
        const val EXTRA_FROM_ALARM = "from_alarm"

        fun start(context: Context, fromAlarm: Boolean) {
            val intent = Intent(context, MorningBriefingService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_FROM_ALARM, fromAlarm)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MorningBriefingService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
