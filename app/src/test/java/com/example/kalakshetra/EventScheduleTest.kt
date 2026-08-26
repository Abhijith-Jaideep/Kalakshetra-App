package com.example.kalakshetra

import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.EventSchedule
import com.example.kalakshetra.data.model.EventSlot
import com.example.kalakshetra.data.model.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * These assert properties of the returned date rather than hard-coded calendar facts,
 * so they stay correct no matter when they run.
 */
class EventScheduleTest {

    private fun dateOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }.timeInMillis

    private fun dayOfWeekOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_WEEK)

    private fun dayOfMonthOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_MONTH)

    private val millisPerDay = 24L * 60L * 60L * 1000L

    @Test
    fun `weekly occurrence lands on the requested weekday`() {
        val from = dateOf(2026, Calendar.AUGUST, 17)

        val next = EventSchedule.nextWeekly(dayOfWeek = Calendar.SUNDAY, fromMillis = from)

        assertEquals(Calendar.SUNDAY, dayOfWeekOf(next))
    }

    @Test
    fun `weekly occurrence is always within the next seven days`() {
        val from = dateOf(2026, Calendar.AUGUST, 17)

        for (targetDay in Calendar.SUNDAY..Calendar.SATURDAY) {
            val next = EventSchedule.nextWeekly(dayOfWeek = targetDay, fromMillis = from)

            assertEquals(targetDay, dayOfWeekOf(next))
            assertTrue("must not be in the past", next >= from - millisPerDay)
            assertTrue("must be within a week", next < from + 7 * millisPerDay)
        }
    }

    @Test
    fun `an event running today registers for today, not next week`() {
        val from = dateOf(2026, Calendar.AUGUST, 17)
        val today = dayOfWeekOf(from)

        val next = EventSchedule.nextWeekly(dayOfWeek = today, fromMillis = from)

        assertEquals(dayOfMonthOf(from), dayOfMonthOf(next))
    }

    @Test
    fun `monthly occurrence lands on the nth requested weekday`() {
        val from = dateOf(2026, Calendar.AUGUST, 1)

        val next = EventSchedule.nextMonthlyNthWeekday(
            dayOfWeek = Calendar.SATURDAY,
            weekOfMonth = 2,
            fromMillis = from
        )

        assertEquals(Calendar.SATURDAY, dayOfWeekOf(next))

        // The 2nd occurrence of a weekday always falls between the 8th and the 14th.
        val dayOfMonth = dayOfMonthOf(next)
        assertTrue("2nd Saturday was day $dayOfMonth", dayOfMonth in 8..14)
    }

    @Test
    fun `monthly occurrence rolls forward once this month's has passed`() {
        // Start late in the month, after any 2nd Saturday.
        val from = dateOf(2026, Calendar.AUGUST, 25)

        val next = EventSchedule.nextMonthlyNthWeekday(
            dayOfWeek = Calendar.SATURDAY,
            weekOfMonth = 2,
            fromMillis = from
        )

        assertTrue("must be in the future", next > from)
        assertEquals(Calendar.SATURDAY, dayOfWeekOf(next))
        assertTrue(dayOfMonthOf(next) in 8..14)
    }

    @Test
    fun `weekly event resolves to a date`() {
        val event = Event(
            id = "aarkum-paadam",
            recurrence = Recurrence.WEEKLY,
            dayOfWeek = Calendar.SUNDAY
        )

        val next = EventSchedule.nextOccurrence(event, dateOf(2026, Calendar.AUGUST, 17))

        assertEquals(Calendar.SUNDAY, dayOfWeekOf(next!!))
    }

    @Test
    fun `on request event has no computed date`() {
        val event = Event(id = "kelkkatha-shabdam", recurrence = Recurrence.ON_REQUEST)

        assertNull(EventSchedule.nextOccurrence(event, dateOf(2026, Calendar.AUGUST, 17)))
    }

    @Test
    fun `weekly event without a weekday has no computed date`() {
        // Guards against a Firestore document that sets recurrence but forgets dayOfWeek.
        val event = Event(id = "broken", recurrence = Recurrence.WEEKLY, dayOfWeek = 0)

        assertNull(EventSchedule.nextOccurrence(event, dateOf(2026, Calendar.AUGUST, 17)))
    }

    // ---------------------------------------------------- a day that is already over

    private fun sundayEvent(endMinuteOfDay: Int) = Event(
        recurrence = Recurrence.WEEKLY,
        dayOfWeek = Calendar.SUNDAY,
        slots = mapOf(
            "slot1" to EventSlot(limit = 15, endMinuteOfDay = 780),
            "slot2" to EventSlot(limit = 20, endMinuteOfDay = endMinuteOfDay)
        )
    )

    private fun sundayAt(hour: Int, minute: Int = 0): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.AUGUST)
            set(Calendar.DAY_OF_MONTH, 23) // a Sunday
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun dayOfMonth(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_MONTH)

    @Test
    fun `before the last sitting ends, today is still the next occurrence`() {
        val event = sundayEvent(endMinuteOfDay = 1020)

        assertEquals(23, dayOfMonth(EventSchedule.nextOccurrence(event, sundayAt(16))!!))
    }

    @Test
    fun `once the last sitting ends, the next occurrence is the following week`() {
        val event = sundayEvent(endMinuteOfDay = 1020)

        // 17:00 exactly: the session is over, so today is spent.
        assertEquals(30, dayOfMonth(EventSchedule.nextOccurrence(event, sundayAt(17))!!))
        assertEquals(30, dayOfMonth(EventSchedule.nextOccurrence(event, sundayAt(21))!!))
    }

    @Test
    fun `the last sitting is what counts, not the first`() {
        val event = sundayEvent(endMinuteOfDay = 1020)

        // Past the morning slot's 13:00 but not the afternoon's 17:00.
        assertFalse(EventSchedule.isSpentToday(event, sundayAt(14)))
    }

    @Test
    fun `an event with no end times behaves as it always did`() {
        // Nothing configured means nothing is knowable, so today stands until midnight
        // rather than being skipped on a guess.
        val event = Event(
            recurrence = Recurrence.WEEKLY,
            dayOfWeek = Calendar.SUNDAY,
            slots = mapOf("slot1" to EventSlot(limit = 15))
        )

        assertFalse(EventSchedule.isSpentToday(event, sundayAt(23, 59)))
        assertEquals(23, dayOfMonth(EventSchedule.nextOccurrence(event, sundayAt(23, 59))!!))
    }

    @Test
    fun `a day that is not the event's day is never spent`() {
        val event = sundayEvent(endMinuteOfDay = 1020)

        // Monday evening, well past 17:00, but not this event's day.
        val monday = sundayAt(21) + 24L * 60 * 60 * 1000

        assertFalse(EventSchedule.isSpentToday(event, monday))
    }

    @Test
    fun `a spent monthly occurrence rolls into the next month`() {
        // Ganamela: second Saturday. 8 August 2026 is the second Saturday.
        val ganamela = Event(
            recurrence = Recurrence.MONTHLY_NTH_WEEKDAY,
            dayOfWeek = Calendar.SATURDAY,
            weekOfMonth = 2,
            slots = mapOf("slot1" to EventSlot(limit = 10, endMinuteOfDay = 1020))
        )

        val secondSaturdayEvening = Calendar.getInstance().apply {
            set(2026, Calendar.AUGUST, 8, 21, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = Calendar.getInstance().apply {
            timeInMillis = EventSchedule.nextOccurrence(ganamela, secondSaturdayEvening)!!
        }

        assertEquals(Calendar.SEPTEMBER, next.get(Calendar.MONTH))
        assertEquals(Calendar.SATURDAY, next.get(Calendar.DAY_OF_WEEK))
    }
}
