package com.bahria.degreeplanner.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.bahria.degreeplanner.data.Course
import java.util.Calendar

/** One optional approximate alarm tomorrow at 9 AM. No paid services or exact-alarm permission. */
object ReminderScheduler {
    fun scheduleTomorrow(context: Context, semester: String, planned: List<Course>) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("semester", semester)
            putExtra("courses", planned.joinToString(", ") { it.code })
        }
        val pending = PendingIntent.getBroadcast(
            context, semester.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, tomorrow.timeInMillis, pending)
    }
}
