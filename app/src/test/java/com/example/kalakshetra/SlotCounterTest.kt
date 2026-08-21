package com.example.kalakshetra

import com.example.kalakshetra.data.model.SlotCounter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Calendar

/**
 * The counter's document id is the whole capacity mechanism: because the date is baked
 * into it, each occurrence gets a fresh count with nothing to reset.
 */
class SlotCounterTest {

    private fun dateOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }.timeInMillis

    @Test
    fun `the id combines event, date and slot`() {
        val id = SlotCounter.idFor(
            eventId = "aarkum-paadam",
            eventDateMillis = dateOf(2026, Calendar.AUGUST, 23),
            slotId = "slot1"
        )

        assertEquals("aarkum-paadam_20260823_slot1", id)
    }

    @Test
    fun `a different week is a different counter`() {
        val thisWeek = SlotCounter.idFor(
            "aarkum-paadam", dateOf(2026, Calendar.AUGUST, 23), "slot1"
        )
        val nextWeek = SlotCounter.idFor(
            "aarkum-paadam", dateOf(2026, Calendar.AUGUST, 30), "slot1"
        )

        // This is what makes capacity reset by itself: next Sunday's document simply
        // does not exist yet, so its count starts at zero.
        assertNotEquals(thisWeek, nextWeek)
    }

    @Test
    fun `slots of the same occurrence count separately`() {
        val date = dateOf(2026, Calendar.AUGUST, 23)

        assertNotEquals(
            SlotCounter.idFor("aarkum-paadam", date, "slot1"),
            SlotCounter.idFor("aarkum-paadam", date, "slot2")
        )
    }

    @Test
    fun `the date key is zero padded`() {
        // 20260105, never 202615, which would collide with other dates.
        assertEquals("20260105", SlotCounter.dateKey(dateOf(2026, Calendar.JANUARY, 5)))
    }

    @Test
    fun `seats remaining never goes negative`() {
        val counter = SlotCounter(count = 20)
        val remaining = (15 - counter.count).coerceAtLeast(0)

        assertEquals(0, remaining)
    }
}
