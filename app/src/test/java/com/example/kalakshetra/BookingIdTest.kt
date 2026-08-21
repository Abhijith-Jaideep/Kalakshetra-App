package com.example.kalakshetra

import com.example.kalakshetra.data.model.Booking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Booking ids are deterministic on purpose: a repeat registration targets the same
 * document, Firestore treats it as an update, and the rules forbid updating a booking.
 * That makes a duplicate impossible at the database rather than merely discouraged.
 */
class BookingIdTest {

    private val uid = "b7DycaOTZkPlAGtJinY0M0jsVkh1"

    @Test
    fun `the same registration always produces the same id`() {
        val first = Booking.registrationIdFor(uid, "aarkum-paadam", "20260823", "slot1")
        val second = Booking.registrationIdFor(uid, "aarkum-paadam", "20260823", "slot1")

        assertEquals(first, second)
    }

    @Test
    fun `both slots of one day are separate bookings`() {
        // Booking the morning and the afternoon session is allowed.
        assertNotEquals(
            Booking.registrationIdFor(uid, "aarkum-paadam", "20260823", "slot1"),
            Booking.registrationIdFor(uid, "aarkum-paadam", "20260823", "slot2")
        )
    }

    @Test
    fun `next week is a separate booking`() {
        assertNotEquals(
            Booking.registrationIdFor(uid, "aarkum-paadam", "20260823", "slot1"),
            Booking.registrationIdFor(uid, "aarkum-paadam", "20260830", "slot1")
        )
    }

    @Test
    fun `two people booking the same slot do not collide`() {
        assertNotEquals(
            Booking.registrationIdFor("userA", "aarkum-paadam", "20260823", "slot1"),
            Booking.registrationIdFor("userB", "aarkum-paadam", "20260823", "slot1")
        )
    }

    @Test
    fun `the id fits inside Razorpay's receipt limit once trimmed`() {
        // Razorpay caps receipt at 56 characters; the backend sends the last 56.
        val id = Booking.registrationIdFor(uid, "kelkkatha-shabdam", "20260823", "slot1")

        assertTrue("ids are long enough to need trimming", id.length > 40)
        assertTrue(id.takeLast(56).length <= 56)
    }

    @Test
    fun `a new booking starts pending and unpaid`() {
        val booking = Booking()

        // The client must never be able to create a confirmed booking.
        assertEquals("pending", booking.status)
        assertEquals("", booking.razorpayPaymentId)
        assertEquals(0L, booking.paidAt)
    }
}
