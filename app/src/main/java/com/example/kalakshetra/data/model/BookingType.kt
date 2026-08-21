package com.example.kalakshetra.data.model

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
    /** Booking submitted; payment claimed but not yet confirmed by an admin. */
    const val PENDING = "pending"
    const val CONFIRMED = "confirmed"
    const val CANCELLED = "cancelled"
}
