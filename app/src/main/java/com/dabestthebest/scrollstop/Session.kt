package com.dabestthebest.scrollstop

internal const val MINUTE = 60_000L

internal data class Limits(val scrolls: Int?, val minutes: Int?)
internal enum class PauseReason(val label: String) {
    SCROLLS("Scroll limit"), TIME("Time limit"), REMINDER("Daily reminder"), PREVIEW("Practice pause")
}

internal class Session(start: Long) {
    var active = false
        private set
    var scrolls = 0
        private set
    var elapsed = 0L
        private set
    var snoozed = false
        private set
    private var snoozeUntil = 0L
    private var countFrom = start
    private var leftAt: Long? = null
    private var lastSwipe: Long? = null

    fun advance(now: Long, counting: Boolean = true): Long {
        val delta = if (active && counting) now - countFrom else 0L
        countFrom = now
        elapsed += delta
        return delta
    }

    fun foreground(target: Boolean, now: Long) {
        if (target == active) return
        if (target) {
            if (leftAt?.let { now - it >= 3 * MINUTE } == true) reset(now)
        } else {
            leftAt = now
            lastSwipe = null
        }
        active = target
        countFrom = now
    }

    fun swipe(now: Long): Boolean {
        if (!active) return false
        if (lastSwipe?.let { now - it < 450 } == true) return false
        lastSwipe = now
        scrolls++
        return true
    }

    fun reason(now: Long, limits: Limits, reminder: Boolean): PauseReason? {
        if (!active || now < snoozeUntil) return null
        return when {
            reminder -> PauseReason.REMINDER
            limits.scrolls?.let { scrolls >= it } == true -> PauseReason.SCROLLS
            limits.minutes?.let { elapsed >= it * MINUTE } == true -> PauseReason.TIME
            snoozed -> PauseReason.TIME
            else -> null
        }
    }

    fun snooze(now: Long): Boolean {
        if (!active || snoozed) return false
        snoozed = true
        snoozeUntil = now + 5 * MINUTE
        return true
    }

    fun reset(now: Long) {
        active = false
        scrolls = 0
        elapsed = 0
        snoozed = false
        snoozeUntil = 0
        lastSwipe = null
        leftAt = null
        countFrom = now
    }
}
