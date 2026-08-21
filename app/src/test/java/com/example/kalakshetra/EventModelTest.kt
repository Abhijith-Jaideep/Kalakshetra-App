package com.example.kalakshetra

import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.EventSlot
import com.example.kalakshetra.data.source.EventDataSource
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
    fun `fallback events carry the prices actually charged`() {
        val events = EventDataSource.events.associateBy { it.id }

        // These must match the Firestore documents, because the security rules verify
        // a booking's amount against the event and would reject a mismatch.
        assertEquals(100, events.getValue("aarkum-paadam").price)
        assertEquals(600, events.getValue("ganamela").price)
        assertEquals(600, events.getValue("special-event").price)
        assertEquals(5000, events.getValue("kelkkatha-shabdam").price)
    }

    @Test
    fun `aarkum paadam has both sunday sittings with their own limits`() {
        val event = EventDataSource.events.first { it.id == "aarkum-paadam" }

        assertEquals(15, event.slots.getValue("slot1").limit)
        assertEquals(20, event.slots.getValue("slot2").limit)
        assertTrue(event.live)
    }

    @Test
    fun `ganamela keeps its six four split`() {
        val slot = EventDataSource.events
            .first { it.id == "ganamela" }
            .slots
            .getValue("slot1")

        assertEquals(10, slot.limit)
        assertEquals(6, slot.maleLimit)
        assertEquals(4, slot.femaleLimit)
        assertEquals(slot.limit, slot.maleLimit + slot.femaleLimit)
    }
}
