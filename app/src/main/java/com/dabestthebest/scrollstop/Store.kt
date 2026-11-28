package com.dabestthebest.scrollstop

import android.content.Context
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

internal data class Target(val packageName: String, val label: String, val monogram: String, val detail: String)
internal val TARGETS = listOf(
    Target("com.instagram.android", "Instagram", "IG", "Reels & feed"),
    Target("com.google.android.youtube", "YouTube", "YT", "Shorts & video")
)

internal data class Totals(val scrolls: Int = 0, val millis: Long = 0)

internal class Store(context: Context) {
    private val prefs = context.getSharedPreferences("scroll-stop", Context.MODE_PRIVATE)
    var setupComplete: Boolean
        get() = prefs.getBoolean("setup_complete", false)
        set(value) { prefs.edit().putBoolean("setup_complete", value).apply() }
    var useScrollLimit: Boolean
        get() = prefs.getBoolean("scroll_on", true)
        set(value) { prefs.edit().putBoolean("scroll_on", value).apply() }
    var scrollLimit: Int
        get() = prefs.getInt("scroll_limit", 30)
        set(value) { prefs.edit().putInt("scroll_limit", value).apply() }
    var useTimeLimit: Boolean
        get() = prefs.getBoolean("time_on", true)
        set(value) { prefs.edit().putBoolean("time_on", value).apply() }
    var timeLimit: Int
        get() = prefs.getInt("time_limit", 15)
        set(value) { prefs.edit().putInt("time_limit", value).apply() }
    var targets: Set<String>
        get() = prefs.getStringSet("targets", TARGETS.map { it.packageName }.toSet()).orEmpty()
        set(value) { prefs.edit().putStringSet("targets", value).apply() }
    var alarms: Set<Int>
        get() = prefs.getStringSet("alarms", emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        set(value) {
            val edit = prefs.edit().putStringSet("alarms", value.map { it.toString() }.toSet())
            (alarms - value).forEach { edit.remove(reminderKey(it)) }
            edit.apply()
        }
    val reminderPending: Boolean
        get() {
            val today = LocalDate.now().toEpochDay()
            return alarms.any { prefs.getLong(reminderKey(it), Long.MIN_VALUE) == today }
        }

    fun queueReminder(occurrence: ReminderOccurrence) {
        prefs.edit().putLong(reminderKey(occurrence.minute), occurrence.epochDay).apply()
    }

    fun clearPendingReminders() {
        val edit = prefs.edit()
        alarms.forEach { edit.remove(reminderKey(it)) }
        edit.apply()
    }

    private fun reminderKey(minute: Int) = "reminder_pending:$minute"

    fun limits() = Limits(scrollLimit.takeIf { useScrollLimit }, timeLimit.takeIf { useTimeLimit })

    fun today() = totals(LocalDate.now())

    fun recordScroll() = add(LocalDate.now(), 1, 0)

    fun recordTime(delta: Long) {
        if (delta <= 0) return
        val zone = ZoneId.systemDefault()
        val end = System.currentTimeMillis()
        val date = Instant.ofEpochMilli(end).atZone(zone).toLocalDate()
        val midnight = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val before = (midnight - (end - delta)).coerceIn(0, delta)
        if (before > 0) add(date.minusDays(1), 0, before)
        if (delta > before) add(date, 0, delta - before)
    }

    private fun totals(date: LocalDate) = Totals(
        prefs.getInt("scrolls:$date", 0), prefs.getLong("millis:$date", 0L)
    )

    private fun add(date: LocalDate, scrolls: Int, millis: Long) {
        val total = totals(date)
        val edit = prefs.edit()
            .putInt("scrolls:$date", total.scrolls + scrolls)
            .putLong("millis:$date", total.millis + millis)
        val old = date.minusDays(2)
        edit.remove("scrolls:$old").remove("millis:$old").apply()
    }
}
