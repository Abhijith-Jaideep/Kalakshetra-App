package com.example.kalakshetra.data.model

import com.example.kalakshetra.R

/**
 * Stored as a plain string on [Booking] so Firestore documents stay readable
 * and adding a type later does not break existing documents.
 */
object BookingType {
    const val EVENT_PARTICIPATION = "event_participation"
    const val HALL_RENTAL = "hall_rental"

    /** Joining a karaoke batch: admission fee (first time only) plus the first month. */
    const val KARAOKE_MEMBERSHIP = "karaoke_membership"

    /** A monthly karaoke fee paid by an existing member. */
    const val KARAOKE_MONTHLY = "karaoke_monthly"
}

object BookingStatus {
    /**
     * Submitted and waiting for the owner to accept it, with no money involved yet.
     *
     * Only hall rentals start here. The hall is one room on one date, so whether a
     * booking can happen at all is a judgement the owner makes by looking at the
     * calendar; taking payment first would mean refunding anything that clashes.
     */
    const val REQUESTED = "requested"

    /**
     * The owner accepted the request and payment is now expected in the app.
     *
     * Unused while [HallRentalPolicy.COLLECT_PAYMENT_IN_APP] is off, which is the
     * current arrangement: approving settles the booking outright because the money
     * changes hands off the app. Kept so that switching the flag on needs no new
     * status and no migration of documents already written.
     */
    const val APPROVED = "approved"

    /** Booking submitted; payment claimed but not yet confirmed by an admin. */
    const val PENDING = "pending"
    const val CONFIRMED = "confirmed"
    const val CANCELLED = "cancelled"

    /**
     * How a status should read on screen. Falls back to the raw value capitalised, so
     * a status written by the backend that the app has not heard of still displays.
     */
    fun labelOf(status: String): String = when (status) {
        REQUESTED -> AppStrings.get(R.string.booking_status_requested)
        APPROVED -> AppStrings.get(R.string.booking_status_approved)
        PENDING -> AppStrings.get(R.string.booking_status_pending)
        CONFIRMED -> AppStrings.get(R.string.booking_status_confirmed)
        CANCELLED -> AppStrings.get(R.string.booking_status_cancelled)
        else -> status.replaceFirstChar { it.uppercase() }
    }
}

/**
 * How hall rentals are settled.
 *
 * The app records the request and the amount either way; this only decides whether
 * the money moves through Razorpay or off the app entirely.
 *
 * Mirrored in apps-script/Code.gs, which decides what an approval writes back. Change
 * both together, or an approved booking will sit waiting for a payment the app never
 * offers to take.
 */
object HallRentalPolicy {

    /**
     * False: approving a request confirms it outright, and the owner collects the
     * money by bank transfer or in person.
     *
     * True: approving moves the booking to [BookingStatus.APPROVED] and a Pay Now
     * button appears for the customer, the same Razorpay flow events already use.
     */
    const val COLLECT_PAYMENT_IN_APP = false

    /**
     * Whether the customer can pay this booking from inside the app right now.
     *
     * Events and memberships are payable as soon as they exist, because the booking is
     * written immediately before Razorpay opens and a payment that fell through leaves
     * one stranded at [BookingStatus.PENDING] with no other way to settle it.
     *
     * A hall rental waits on the owner. While it is only requested it is not payable
     * at any price, and once approved it is payable only if hall rentals are being
     * settled in the app at all. The backend enforces the same rule, so this is what
     * to show, not what to trust.
     */
    fun isPayableInApp(booking: Booking): Boolean = when (booking.bookingType) {
        BookingType.HALL_RENTAL ->
            COLLECT_PAYMENT_IN_APP && booking.status == BookingStatus.APPROVED

        else -> booking.status == BookingStatus.PENDING
    }
}
