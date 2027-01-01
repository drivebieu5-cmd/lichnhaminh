package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.tts.MorningBriefingService

object NotificationHelper {
    const val CHANNEL_MORNING = "morning_briefing_channel"
    const val CHANNEL_PLAYBACK = "playback_channel"
    const val NOTIFICATION_ID_PLAYBACK = 1001
    const val NOTIFICATION_ID_SUMMARY = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val morningChannel = NotificationChannel(
            CHANNEL_MORNING,
            context.getString(R.string.notification_channel_morning),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_morning_desc)
            enableVibration(true)
        }

        val playbackChannel = NotificationChannel(
            CHANNEL_PLAYBACK,
            context.getString(R.string.notification_channel_playback),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_playback_desc)
            setSound(null, null)
        }

        nm.createNotificationChannel(morningChannel)
        nm.createNotificationChannel(playbackChannel)
    }

    fun buildPlaybackNotification(context: Context, subtitle: String): Notification {
        ensureChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, MorningBriefingService::class.java).apply {
                action = MorningBriefingService.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_PLAYBACK)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Lịch Nhà Mình đang đọc bản tin")
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Dừng đọc", stopIntent)
            .build()
    }
}
