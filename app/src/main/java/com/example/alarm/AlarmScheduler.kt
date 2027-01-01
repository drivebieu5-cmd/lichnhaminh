package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.calendar.VietnameseLunarCalendar
import com.example.data.model.AppSettings
import java.util.Calendar

object AlarmScheduler {
    private const val REQUEST_CODE_MORNING = 6201

    /**
     * Pure helper to compute the next trigger time in millis for testing and scheduling.
     */
    fun computeNextTriggerMillis(
        now: Calendar,
        hour: Int,
        minute: Int,
        activeIsoDays: Set<Int>
    ): Long? {
        if (activeIsoDays.isEmpty()) return null
        val candidate = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Check today up to 7 days ahead
        for (offset in 0..7) {
            val test = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val isoDay = VietnameseLunarCalendar.toIsoDayOfWeek(test.get(Calendar.DAY_OF_WEEK))
            if (isoDay in activeIsoDays && test.timeInMillis > now.timeInMillis + 1000L) {
                return test.timeInMillis
            }
        }
        return null
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleNext(context: Context, settings: AppSettings): Long? {
        val am = context.getSystemService(AlarmManager::class.java) ?: return null
        val pending = buildPendingIntent(context)

        if (!settings.alarmEnabled || settings.alarmDaysOfWeek.isEmpty()) {
            am.cancel(pending)
            return null
        }

        val triggerAt = computeNextTriggerMillis(
            now = Calendar.getInstance(),
            hour = settings.alarmHour,
            minute = settings.alarmMinute,
            activeIsoDays = settings.alarmDaysOfWeek
        ) ?: run {
            am.cancel(pending)
            return null
        }

        val canExact = canScheduleExactAlarms(context)
        try {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
        return triggerAt
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(buildPendingIntent(context))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MorningAlarmReceiver::class.java).apply {
            action = MorningAlarmReceiver.ACTION_MORNING_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MORNING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
