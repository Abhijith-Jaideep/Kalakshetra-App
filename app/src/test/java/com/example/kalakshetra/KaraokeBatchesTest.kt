package com.example.kalakshetra

import com.example.kalakshetra.data.model.KaraokeBatchType
import com.example.kalakshetra.data.model.KaraokeBatches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KaraokeBatchesTest {

    @Test
    fun `there are two batches, each capped at twenty`() {
        assertEquals(2, KaraokeBatches.all.size)

        // Twenty per batch, not twenty shared between them.
        KaraokeBatches.all.forEach { batch ->
            assertEquals(20, batch.limit)
        }
    }

    @Test
    fun `only the pink batch is ladies only`() {
        assertTrue(KaraokeBatches.byId(KaraokeBatchType.PINK)!!.ladiesOnly)
        assertFalse(KaraokeBatches.byId(KaraokeBatchType.GENERAL)!!.ladiesOnly)
    }

    @Test
    fun `batches carry their real timings`() {
        assertEquals("3:00 PM - 5:00 PM", KaraokeBatches.byId(KaraokeBatchType.PINK)!!.timing)
        assertEquals(
            "6:00 PM - 9:00 PM",
            KaraokeBatches.byId(KaraokeBatchType.GENERAL)!!.timing
        )
    }

    @Test
    fun `an unknown batch id returns nothing rather than guessing`() {
        assertNull(KaraokeBatches.byId("weekend"))
        assertNull(KaraokeBatches.byId(""))
    }

    @Test
    fun `seat accounting reflects members joined`() {
        val batch = KaraokeBatches.byId(KaraokeBatchType.GENERAL)!!.copy(memberCount = 18)

        assertEquals(2, batch.seatsRemaining)
        assertFalse(batch.isFull)
        assertTrue(batch.copy(memberCount = 20).isFull)
        assertEquals(0, batch.copy(memberCount = 25).seatsRemaining)
    }
}
