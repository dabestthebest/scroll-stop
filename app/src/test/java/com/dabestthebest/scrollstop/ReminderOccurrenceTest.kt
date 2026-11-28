package com.dabestthebest.scrollstop

import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderOccurrenceTest {
    @Test fun eachReminderKeepsItsOwnDueDateWhenAnotherIsLate() {
        val beforeReminders = ZonedDateTime.parse("2026-11-28T19:00:00Z")
        val first = ReminderOccurrence.next(20 * 60, beforeReminders)
        val second = ReminderOccurrence.next(20 * 60 + 5, beforeReminders)
        val lateDelivery = beforeReminders.plusMinutes(70)

        assertTrue(first.isOn(lateDelivery.toLocalDate()))
        assertTrue(second.isOn(lateDelivery.toLocalDate()))
        assertTrue(second.timeIn(lateDelivery.zone).isBefore(lateDelivery))
        assertEquals(first.epochDay + 1, ReminderOccurrence.next(first.minute, lateDelivery).epochDay)
    }

    @Test fun reminderDeliveredAfterMidnightDoesNotBelongToTheNewDay() {
        val beforeMidnight = ZonedDateTime.parse("2026-11-28T23:50:00-05:00[America/New_York]")
        val reminder = ReminderOccurrence.next(23 * 60 + 55, beforeMidnight)
        val lateDelivery = beforeMidnight.plusMinutes(15)

        assertFalse(reminder.isOn(lateDelivery.toLocalDate()))
        val next = ReminderOccurrence.next(reminder.minute, lateDelivery)
        assertTrue(next.isOn(lateDelivery.toLocalDate()))
        assertEquals(23, next.timeIn(lateDelivery.zone).hour)
        assertEquals(55, next.timeIn(lateDelivery.zone).minute)
    }
}
