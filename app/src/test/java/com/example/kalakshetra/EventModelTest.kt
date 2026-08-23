package com.example.kalakshetra

import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.EventSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventModelTest {

    @Test
    fun `slots come back in a stable order`() {
        val event = Event(
            slots = mapOf(
                "slot2" to EventSlot(label = "afternoon", limit = 20),
                "slot1" to EventSlot(label = "morning", limit = 15)
            )
        )

        // Map iteration order is not guaranteed, so the UI would otherwise show the
        // afternoon session first at random.
        assertEquals(listOf("slot1", "slot2"), event.orderedSlots.map { it.first })
    }

    @Test
    fun `total seats add up across slots`() {
        val event = Event(
            slots = mapOf(
                "slot1" to EventSlot(limit = 15),
                "slot2" to EventSlot(limit = 20)
            )
        )

        assertEquals(35, event.totalSeats)
    }

    @Test
    fun `gender is only required when a slot splits by it`() {
        val plain = Event(slots = mapOf("slot1" to EventSlot(limit = 10)))
        val split = Event(
            slots = mapOf("slot1" to EventSlot(limit = 10, maleLimit = 6, femaleLimit = 4))
        )

        assertFalse(plain.requiresGender)
        assertTrue(split.requiresGender)
    }

    @Test
    fun `an event with no slots reports nothing bookable`() {
        val event = Event()

        assertEquals(0, event.totalSeats)
        assertFalse(event.requiresGender)
        assertTrue(event.orderedSlots.isEmpty())
    }

    @Test
    fun `a gender split is only coherent when the halves add up to the limit`() {
        // The rules enforce each half separately, so a slot whose parts do not sum to
        // its limit either strands seats or oversells them.
        val split = EventSlot(label = "Session", limit = 10, maleLimit = 6, femaleLimit = 4)

        assertEquals(split.limit, split.maleLimit + split.femaleLimit)
    }
}
