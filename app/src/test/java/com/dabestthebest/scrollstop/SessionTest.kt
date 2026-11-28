package com.dabestthebest.scrollstop

import org.junit.Assert.*
import org.junit.Test

class SessionTest {
    private val noLimits = Limits(null, null)

    @Test fun countsDebouncedScrollsOnlyInTheForeground() {
        val session = Session(0)
        assertFalse(session.swipe(10))
        session.foreground(true, 20)
        assertTrue(session.swipe(100))
        assertFalse(session.swipe(420))
        assertTrue(session.swipe(550))
        assertEquals(2, session.scrolls)
        assertEquals(PauseReason.SCROLLS, session.reason(550, Limits(2, null), false))
        assertNull(session.reason(550, noLimits, false))
    }

    @Test fun timeDoesNotAccumulateWhileAwayOrOnThePauseScreen() {
        val session = Session(0)
        session.foreground(true, 0)
        assertEquals(45_000L, session.advance(45_000))
        assertEquals(0L, session.advance(60_000, counting = false))
        session.foreground(false, 60_000)
        assertEquals(0L, session.advance(90_000))
        session.foreground(true, 90_000)
        assertEquals(15_000L, session.advance(105_000))
        assertEquals(PauseReason.TIME, session.reason(105_000, Limits(null, 1), false))
    }

    @Test fun shortBreakKeepsSessionAndThreeMinutesAwayResetsIt() {
        val session = Session(0)
        session.foreground(true, 0)
        session.swipe(100)
        session.advance(1000)
        assertTrue(session.snooze(1000))
        session.foreground(false, 2000)
        session.foreground(true, 2000 + 3 * MINUTE - 1)
        assertEquals(1, session.scrolls)
        assertTrue(session.snoozed)
        session.foreground(false, 300_000)
        session.foreground(true, 300_000 + 3 * MINUTE)
        assertEquals(0, session.scrolls)
        assertEquals(0L, session.elapsed)
        assertFalse(session.snoozed)
    }

    @Test fun reminderWaitsForForegroundAndSnoozeCanOnlyBeUsedOnce() {
        val session = Session(0)
        assertNull(session.reason(0, noLimits, true))
        session.foreground(true, 10)
        assertEquals(PauseReason.REMINDER, session.reason(10, noLimits, true))
        assertTrue(session.snooze(10))
        assertNull(session.reason(5 * MINUTE + 9, noLimits, true))
        assertFalse(session.snooze(5 * MINUTE + 10))
        assertEquals(PauseReason.TIME, session.reason(5 * MINUTE + 10, noLimits, false))
        session.reset(5 * MINUTE + 11)
        assertNull(session.reason(5 * MINUTE + 11, noLimits, true))
        assertFalse(session.snoozed)
    }
}
