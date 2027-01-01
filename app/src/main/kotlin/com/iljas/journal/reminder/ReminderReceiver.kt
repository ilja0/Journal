package com.iljas.journal.reminder

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.iljas.journal.MainActivity
import com.iljas.journal.R

class ReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    ReminderScheduler.ensureNotificationChannel(context)

    val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED

    if (canPost) {
      val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val openPendingIntent = PendingIntent.getActivity(
        context,
        0,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_monochrome)
        .setContentTitle("Zeit für dein Journal")
        .setContentText("Schreib kurz über deinen Tag und halte deine Flamme am Laufen.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setContentIntent(openPendingIntent)
        .setAutoCancel(true)
        .build()

      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.notify(ReminderScheduler.NOTIFICATION_ID, notification)
    }

    // Schedule the next day's reminder automatically
    ReminderScheduler.rescheduleFromPrefs(context)
  }
}
