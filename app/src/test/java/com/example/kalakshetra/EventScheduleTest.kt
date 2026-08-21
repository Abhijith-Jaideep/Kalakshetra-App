package com.example.kalakshetra

import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.EventSchedule
import com.example.kalakshetra.data.model.Recurrence
import org.junit.Assert.assertEquals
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
}
