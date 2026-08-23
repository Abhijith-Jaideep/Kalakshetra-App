package com.example.kalakshetra

import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.HallRentalPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the rule that a studio booking is approved by hand before any money is asked
 * for, and that events and memberships are unaffected by it.
 */
class StudioApprovalTest {

    private fun hallRental(status: String) = Booking(
        bookingType = BookingType.HALL_RENTAL,
        status = status,
        totalAmount = 12000
    )

    private fun eventBooking(status: String) = Booking(
        bookingType = BookingType.EVENT_PARTICIPATION,
        status = status,
        totalAmount = 200
    )

    @Test
    fun `a requested studio booking cannot be paid`() {
        assertFalse(HallRentalPolicy.isPayableInApp(hallRental(BookingStatus.REQUESTED)))
    }

    @Test
    fun `a confirmed studio booking cannot be paid again`() {
        assertFalse(HallRentalPolicy.isPayableInApp(hallRental(BookingStatus.CONFIRMED)))
    }

    @Test
    fun `a cancelled studio booking cannot be paid`() {
        assertFalse(HallRentalPolicy.isPayableInApp(hallRental(BookingStatus.CANCELLED)))
    }

    @Test
    fun `an approved studio booking is payable only when the app collects payment`() {
        val approved = hallRental(BookingStatus.APPROVED)

        assertEquals(
            HallRentalPolicy.COLLECT_PAYMENT_IN_APP,
            HallRentalPolicy.isPayableInApp(approved)
        )
    }

    @Test
    fun `an unpaid event registration is still payable`() {
        assertTrue(HallRentalPolicy.isPayableInApp(eventBooking(BookingStatus.PENDING)))
    }

    @Test
    fun `a confirmed event registration is not payable`() {
        assertFalse(HallRentalPolicy.isPayableInApp(eventBooking(BookingStatus.CONFIRMED)))
    }

    @Test
    fun `a studio booking is never payable merely for being pending`() {
        // 'pending' means "created, payment expected" for every other booking type.
        // A hall rental must not inherit that meaning, or approval could be skipped.
        assertFalse(HallRentalPolicy.isPayableInApp(hallRental(BookingStatus.PENDING)))
    }

    @Test
    fun `statuses read as plain english`() {
        assertEquals("Awaiting approval", BookingStatus.labelOf(BookingStatus.REQUESTED))
        assertEquals("Approved", BookingStatus.labelOf(BookingStatus.APPROVED))
        assertEquals("Confirmed", BookingStatus.labelOf(BookingStatus.CONFIRMED))
    }

    @Test
    fun `an unknown status still displays rather than showing nothing`() {
        assertEquals("Expired", BookingStatus.labelOf("expired"))
    }
}
