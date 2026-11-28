package com.dabestthebest.scrollstop

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = Store(context)
        if (intent.action == DAILY && intent.getIntExtra("minute", -1) in store.alarms) {
            store.reminderPending = true
            ScrollService.connected?.checkReminder()
        }
        schedule(context, store)
    }

    companion object {
        private const val DAILY = "com.dabestthebest.scrollstop.DAILY"

        internal fun schedule(context: Context, store: Store) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val now = ZonedDateTime.now()
            val next = store.alarms.map { minute ->
                val time = now.toLocalDate().atTime(minute / 60, minute % 60)
                val today = time.atZone(now.zone)
                minute to if (today.isAfter(now)) today else time.plusDays(1).atZone(now.zone)
            }.minByOrNull { it.second.toInstant() }
            val intent = Intent(context, ReminderReceiver::class.java).setAction(DAILY)
                .putExtra("minute", next?.first ?: -1)
            val pending = PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (next == null) alarms.cancel(pending)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.second.toInstant().toEpochMilli(), pending)
        }
    }
}
