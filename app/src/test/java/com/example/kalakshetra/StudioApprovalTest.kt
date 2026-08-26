package com.example.kalakshetra

import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.HallRentalPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun `a known status is translated rather than shown raw`() {
        // The wording moved into strings.xml so it could be translated, so this can
        // no longer assert on the English. What it can still catch is a status that
        // was never given a resource and so falls through to the raw value: that
        // would surface "Requested" on screen instead of "Awaiting approval".
        //
        // These come back empty in a JVM test because AppStrings has no Context here.
        // Empty is fine for this check; the point is only that it is not the raw
        // status capitalised.
        listOf(
            BookingStatus.REQUESTED,
            BookingStatus.APPROVED,
            BookingStatus.PENDING,
            BookingStatus.CONFIRMED,
            BookingStatus.CANCELLED
        ).forEach { status ->
            assertNotEquals(
                "$status has no resource and fell through to the raw value",
                status.replaceFirstChar { it.uppercase() },
                BookingStatus.labelOf(status)
            )
        }
    }

    @Test
    fun `an unknown status still displays rather than showing nothing`() {
        // A status the app has not heard of, written by the backend, is capitalised
        // and shown as-is. Better a word in English than a blank where a status
        // should be.
        assertEquals("Expired", BookingStatus.labelOf("expired"))
    }
}
