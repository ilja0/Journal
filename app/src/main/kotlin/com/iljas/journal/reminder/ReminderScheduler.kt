package com.iljas.journal.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ReminderScheduler {

  const val CHANNEL_ID = "journal_daily_reminder"
  const val NOTIFICATION_ID = 1001
  private const val REQUEST_CODE = 4201
  private const val PREFS_NAME = "journal_reminder_schedule"
  private const val KEY_ENABLED = "enabled"
  private const val KEY_HOUR = "hour"
  private const val KEY_MINUTE = "minute"

  fun ensureNotificationChannel(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = NotificationChannel(
      CHANNEL_ID,
      "Tägliche Erinnerung",
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = "Erinnert dich täglich daran, dein Journal zu führen."
    }
    manager.createNotificationChannel(channel)
  }

  fun saveAndApply(context: Context, enabled: Boolean, hour: Int, minute: Int) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ENABLED, enabled)
      .putInt(KEY_HOUR, hour)
      .putInt(KEY_MINUTE, minute)
      .apply()

    if (enabled) {
      ensureNotificationChannel(context)
      scheduleNextAlarm(context, hour, minute)
    } else {
      cancelAlarm(context)
    }
  }

  fun rescheduleFromPrefs(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val enabled = prefs.getBoolean(KEY_ENABLED, false)
    if (!enabled) return
    val hour = prefs.getInt(KEY_HOUR, 20)
    val minute = prefs.getInt(KEY_MINUTE, 0)
    ensureNotificationChannel(context)
    scheduleNextAlarm(context, hour, minute)
  }

  fun scheduleNextAlarm(context: Context, hour: Int, minute: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context)

    val trigger = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= System.currentTimeMillis() + 1_000L) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }

    alarmManager.setAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      trigger.timeInMillis,
      pendingIntent,
    )
  }

  fun cancelAlarm(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    alarmManager.cancel(buildPendingIntent(context))
  }

  private fun buildPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java)
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
