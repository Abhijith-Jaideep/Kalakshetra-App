package com.example.kalakshetra.data.model

/**
 * A booking written to the Firestore "bookings" collection.
 *
 * One model covers both booking types. Fields that only apply to one type are left at
 * their defaults for the other:
 *
 *  - [BookingType.EVENT_PARTICIPATION] uses eventId, programName, selectedTimeSlot,
 *    and gender where the event has a gender-split capacity
 *  - [BookingType.HALL_RENTAL] uses organization, email, eventType, hours, fullDay
 *    and the add-on flags
 */
data class Booking(
    val bookingId: String = "",
    val userId: String = "",

    // Common
    val bookingType: String = "",
    val fullName: String = "",
    val phoneNumber: String = "",
    val paymentDate: String = "",
    val baseAmount: Int = 0,
    val gstAmount: Int = 0,
    val totalAmount: Int = 0,
    val status: String = BookingStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),

    // Payment. Written by the Apps Script backend after it verifies the signature,
    // never by the app: a client that could set these could confirm its own booking.
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val paidAt: Long = 0L,

    // Event participation only
    val eventId: String = "",
    val programName: String = "",
    val selectedTimeSlot: String = "",
    /** Which slot of the event ("slot1"), used to find the seat counter. */
    val slotId: String = "",
    /**
     * The specific occurrence this registration is for, as local-midnight millis.
     * Capacity is counted per (eventId, eventDateMillis, slot), so a weekly event's
     * seat limit applies to each week separately.
     */
    val eventDateMillis: Long = 0L,
    /** [Gender.MALE] or [Gender.FEMALE]; only set for gender-split events. */
    val gender: String = "",

    // Karaoke membership only
    /** [KaraokeBatchType.GENERAL] or [KaraokeBatchType.PINK]. */
    val batchId: String = "",
    /** True when this payment includes the one-time admission fee. */
    val includesAdmissionFee: Boolean = false,

    // Hall / studio booking only
    val organization: String = "",
    val email: String = "",
    val eventType: String = "",
    val eventDate: String = "",
    val hours: Int = 0,
    val fullDay: Boolean = false,
    val videoRecording: Boolean = false,
    val youtubeLive: Boolean = false,
    val facebookLive: Boolean = false
) {
    companion object {
        /**
         * Deterministic document id for an event registration: one per user, per
         * event, per occurrence, per slot.
         *
         * Because the id is derived rather than random, registering twice for the same
         * slot targets the same document. Firestore then treats the write as an update,
         * and the rules forbid updating a booking, so a duplicate is impossible at the
         * database level rather than merely discouraged in the UI.
         *
         * The slot is part of the id on purpose: booking both the morning and the
         * afternoon session of the same Sunday is allowed.
         */
        fun registrationIdFor(
            userId: String,
            eventId: String,
            eventDateKey: String,
            slotId: String
        ): String = "${userId}_${eventId}_${eventDateKey}_$slotId"
    }
}
