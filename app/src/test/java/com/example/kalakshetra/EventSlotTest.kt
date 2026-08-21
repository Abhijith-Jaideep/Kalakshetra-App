package com.example.kalakshetra

import com.example.kalakshetra.data.model.EventSlot
import com.example.kalakshetra.data.model.Gender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Seat limits decide who gets turned away at the door, so the arithmetic behind them
 * is worth pinning down.
 */
class EventSlotTest {

    @Test
    fun `a plain slot has no gender split`() {
        val slot = EventSlot(label = "10:00 AM - 1:00 PM", limit = 15)

        assertFalse(slot.hasGenderSplit)
        assertEquals(15, slot.limitFor(Gender.MALE))
        assertEquals(15, slot.limitFor(Gender.FEMALE))
        assertEquals(15, slot.limitFor(""))
    }

    @Test
    fun `ganamela splits ten places into six male and four female`() {
        val slot = EventSlot(
            label = "2:00 PM - 5:00 PM",
            limit = 10,
            maleLimit = 6,
            femaleLimit = 4
        )

        assertTrue(slot.hasGenderSplit)
        assertEquals(6, slot.limitFor(Gender.MALE))
        assertEquals(4, slot.limitFor(Gender.FEMALE))
        assertEquals(6 + 4, slot.limit)
    }

    @Test
    fun `an unknown gender falls back to the overall limit`() {
        // Older accounts predate the gender field, so this path is reachable.
        val slot = EventSlot(limit = 10, maleLimit = 6, femaleLimit = 4)

        assertEquals(10, slot.limitFor(""))
    }

    @Test
    fun `a limit of zero means unlimited rather than closed`() {
        val slot = EventSlot(label = "Open session", limit = 0)

        assertEquals(0, slot.limitFor(Gender.MALE))
    }
}
