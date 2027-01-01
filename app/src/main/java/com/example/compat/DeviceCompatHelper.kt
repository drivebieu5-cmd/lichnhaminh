package com.example.compat

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationManagerCompat
import com.example.alarm.AlarmScheduler

/**
 * Compatibility helpers for Xiaomi Mi 8 SE, Xiaomi Mi 12X, and standard Android 7–16+ devices.
 * Uses zero-permission Intents to guide users through MIUI / HyperOS battery & autostart settings.
 */
object DeviceCompatHelper {
    fun isXiaomiOrMiui(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return manufacturer.contains("xiaomi") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco")
    }

    fun deviceSummary(): String {
        val model = Build.MODEL.orEmpty().ifBlank { "Android" }
        val androidVer = Build.VERSION.RELEASE.orEmpty()
        return "$model • Android $androidVer (API ${Build.VERSION.SDK_INT})"
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canScheduleExactAlarms(context: Context): Boolean =
        AlarmScheduler.canScheduleExactAlarms(context)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openTtsSettings(context: Context) {
        tryOpen(
            context,
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun openInstallTtsData(context: Context) {
        tryOpen(
            context,
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            tryOpen(
                context,
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                },
                appDetailsIntent(context)
            )
        } else {
            openAppDetails(context)
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            appDetailsIntent(context)
        }
        tryOpen(context, intent, appDetailsIntent(context))
    }

    fun openBatteryOptimizationSettings(context: Context) {
        tryOpen(
            context,
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetailsIntent(context)
        )
    }

    fun openXiaomiAutostartSettings(context: Context) {
        val candidates = arrayOf(
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            },
            Intent("miui.intent.action.OP_AUTO_START").apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            },
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
            },
            appDetailsIntent(context)
        )
        tryOpen(context, *candidates)
    }

    fun openAppDetails(context: Context) {
        tryOpen(context, appDetailsIntent(context), Intent(Settings.ACTION_SETTINGS))
    }

    private fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    private fun tryOpen(context: Context, vararg intents: Intent) {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Try next fallback
            }
        }
    }
}
