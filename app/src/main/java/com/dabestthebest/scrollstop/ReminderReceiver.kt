package com.dabestthebest.scrollstop

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = Store(context)
        if (intent.action != DAILY) {
            cancel(context, LEGACY_REQUEST_CODE)
            store.alarms.forEach { schedule(context, it) }
            return
        }

        val minute = intent.getIntExtra("minute", -1)
        if (minute !in store.alarms) return
        val occurrence = ReminderOccurrence(minute, intent.getLongExtra("day", Long.MIN_VALUE))
        if (occurrence.isOn(LocalDate.now())) {
            store.queueReminder(occurrence)
            ScrollService.connected?.checkReminder()
        }
        schedule(context, minute)
    }

    companion object {
        private const val DAILY = "com.dabestthebest.scrollstop.DAILY"
        private const val LEGACY_REQUEST_CODE = 0

        internal fun schedule(context: Context, minute: Int) {
            val now = ZonedDateTime.now()
            val occurrence = ReminderOccurrence.next(minute, now)
            val intent = dailyIntent(context).putExtra("minute", minute).putExtra("day", occurrence.epochDay)
            val pending = PendingIntent.getBroadcast(context, requestCode(minute), intent,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            context.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, occurrence.timeIn(now.zone).toInstant().toEpochMilli(), pending)
        }

        internal fun cancelReminder(context: Context, minute: Int) = cancel(context, requestCode(minute))

        private fun requestCode(minute: Int) = minute + 1

        private fun dailyIntent(context: Context) = Intent(context, ReminderReceiver::class.java).setAction(DAILY)

        private fun cancel(context: Context, requestCode: Int) {
            val pending = PendingIntent.getBroadcast(context, requestCode, dailyIntent(context),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) ?: return
            context.getSystemService(AlarmManager::class.java).cancel(pending)
            pending.cancel()
        }
    }
}

internal data class ReminderOccurrence(val minute: Int, val epochDay: Long) {
    fun isOn(date: LocalDate) = epochDay == date.toEpochDay()

    fun timeIn(zone: ZoneId): ZonedDateTime =
        LocalDate.ofEpochDay(epochDay).atTime(minute / 60, minute % 60).atZone(zone)

    companion object {
        fun next(minute: Int, now: ZonedDateTime): ReminderOccurrence {
            val today = ReminderOccurrence(minute, now.toLocalDate().toEpochDay())
            return if (today.timeIn(now.zone).isAfter(now)) today else today.copy(epochDay = today.epochDay + 1)
        }
    }
}
