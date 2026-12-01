package com.bahria.degreeplanner.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.ui.MainActivity

/** BroadcastReceiver is triggered by AlarmManager and posts a local notification. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val channel = "semester_reminders"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channel, "Semester reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val semester = intent.getStringExtra("semester") ?: "Upcoming semester"
        val courses = intent.getStringExtra("courses") ?: "Review your planned courses"
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Degree plan reminder · $semester")
            .setContentText("Planned courses: $courses")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Review your $semester plan. Planned: $courses"))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(semester.hashCode(), notification)
    }
}
