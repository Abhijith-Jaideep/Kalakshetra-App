package com.example.kalakshetra

import com.example.kalakshetra.ui.components.isPastDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * Covers the past-date guard behind the booking date picker.
 *
 * The picker greys out past days, but a form left open across midnight can still hold
 * one, so submission re-checks. Both date conventions used in the app are exercised:
 * UTC midnight from the picker, and local midnight from an event's schedule.
 */
class BookingDateTest {

    private val dayMillis = 24L * 60 * 60 * 1000

    private fun utcMidnight(daysFromToday: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, daysFromToday)
        }.timeInMillis

    private fun localMidnight(daysFromToday: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, daysFromToday)
        }.timeInMillis

    @Test
    fun `today is not past when picked from the date picker`() {
        assertFalse(isPastDate(utcMidnight(0)))
    }

    @Test
    fun `today is not past when it came from an event schedule`() {
        assertFalse(isPastDate(localMidnight(0)))
    }

    @Test
    fun `tomorrow is not past`() {
        assertFalse(isPastDate(utcMidnight(1)))
        assertFalse(isPastDate(localMidnight(1)))
    }

    @Test
    fun `a date far in the future is not past`() {
        assertFalse(isPastDate(utcMidnight(365)))
    }

    @Test
    fun `yesterday is past when it came from an event schedule`() {
        assertTrue(isPastDate(localMidnight(-1)))
    }

    @Test
    fun `the day before yesterday is past in either convention`() {
        assertTrue(isPastDate(utcMidnight(-2)))
        assertTrue(isPastDate(localMidnight(-2)))
    }

    @Test
    fun `a date far in the past is past`() {
        assertTrue(isPastDate(utcMidnight(-365)))
    }

    @Test
    fun `the boundary sits a full day after the given midnight`() {
        val now = System.currentTimeMillis()

        // A minute of margin either side of the boundary, because isPastDate reads the
        // clock again after this test does. Anything tighter measures the gap between
        // the two readings rather than the rule being tested.
        val minute = 60_000L

        assertFalse(isPastDate(now - dayMillis + minute))
        assertTrue(isPastDate(now - dayMillis - minute))
    }
}
