package com.example.kalakshetra.data.model

import com.google.firebase.firestore.DocumentId

/**
 * An event loaded from the Firestore "events" collection.
 *
 * Every field needs a default value so Firestore can deserialize it.
 *
 * Capacity lives entirely on [slots] so there is one source of truth. An event with a
 * single sitting still gets one slot, which keeps gender splits and seat counts uniform.
 *
 * Note on boolean naming: fields are [live] and [bookable], not isLive/isBookable.
 * Kotlin's "is" prefix makes Firestore serialize the field under a different name than
 * the property, which silently produces false.
 */
data class Event(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val day: String = "",
    val time: String = "",
    val location: String = "",
    /** Badge text shown on the event card, e.g. "Weekly", "Monthly", "Live Stream". */
    val category: String = "",
    /** Shows the LIVE badge and marks this as the next live event on the home page. */
    val live: Boolean = false,
    /** Whether this event accepts registrations. */
    val bookable: Boolean = true,
    /**
     * Participation fee per person, INCLUDING GST. This is exactly what the customer
     * pays and what the payment gateway is asked to charge.
     */
    val price: Int = 0,
    /**
     * Keyed by slot id ("slot1", "slot2") rather than a list, so security rules can
     * look up `slots[slotId].limit` when verifying a seat is available.
     */
    val slots: Map<String, EventSlot> = emptyMap(),

    /** One of [Recurrence]. Drives the date a registration is booked for. */
    val recurrence: String = Recurrence.ON_REQUEST,
    /** Calendar.SUNDAY (1) through Calendar.SATURDAY (7). */
    val dayOfWeek: Int = 0,
    /** For a monthly schedule: 2 means "every 2nd <dayOfWeek> of the month". */
    val weekOfMonth: Int = 0,

    /** Controls display order; lower values appear first. */
    val sortOrder: Int = 0,
    val imageUrl: String = ""
) {
    /** Slots in a stable display order. */
    val orderedSlots: List<Pair<String, EventSlot>>
        get() = slots.entries.sortedBy { it.key }.map { it.key to it.value }

    val totalSeats: Int
        get() = slots.values.sumOf { it.limit }

    val requiresGender: Boolean
        get() = slots.values.any { it.hasGenderSplit }
}
