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

    /*
     * Malayalam versions of the five fields above, for the language switch.
     *
     * These cannot be string resources: they are typed by the owner, not shipped with
     * the app. Any of them may be left empty, which means "not translated yet" -- the
     * English is shown instead, so a half-filled event still reads properly. Filling
     * one in takes effect immediately; nothing needs rebuilding.
     *
     * Only the display fields are duplicated. What gets written onto a booking stays
     * English, so the owner's sheet reads the same whatever language the member used.
     */
    val titleMl: String = "",
    val descriptionMl: String = "",
    val dayMl: String = "",
    val timeMl: String = "",
    val locationMl: String = "",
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

    /**
     * When the last sitting of the day finishes, in minutes past midnight, or 0 when
     * no slot says.
     *
     * Once this has passed the day is over and the event's next date is the following
     * occurrence, not the one that has just finished.
     */
    val lastSlotEndMinuteOfDay: Int
        get() = slots.values.filter { it.hasEndTime }.maxOfOrNull { it.endMinuteOfDay } ?: 0

    /**
     * When the day's first sitting begins, in minutes past midnight, or 0 when no slot
     * says. The earliest, not the latest: an event with a morning and an afternoon
     * sitting starts in the morning.
     */
    val firstSlotStartMinuteOfDay: Int
        get() = slots.values.filter { it.hasStartTime }.minOfOrNull { it.startMinuteOfDay } ?: 0

    val requiresGender: Boolean
        get() = slots.values.any { it.hasGenderSplit }
}
