package com.example.kalakshetra.data.model

/**
 * A bookable time slot within an event.
 *
 * Slots are stored on [Event] as a map keyed by slot id ("slot1", "slot2"), not a list.
 * That is deliberate: security rules can read `slots[slotId].limit` directly, which is
 * what lets the server verify a seat limit. A list would force the app to supply the
 * limit itself, and anything the app supplies it can lie about.
 *
 * Live seat counts are NOT here. They live in [SlotCounter] documents keyed by date, so
 * a weekly event starts fresh every week.
 */
data class EventSlot(
    val label: String = "",
    val limit: Int = 0,
    /** Ganamela's 6 male / 4 female split. Both zero means no gender split. */
    val maleLimit: Int = 0,
    val femaleLimit: Int = 0,
    /**
     * Minutes past midnight when this sitting finishes, so 13:00 is 780.
     *
     * [label] carries the same information but only for a person to read; nothing can
     * decide from "10:00 AM - 1:00 PM" whether the session is over. This is what lets
     * an event stop offering today once today's sittings have ended.
     *
     * Zero means "not configured", and the event then behaves as it always did: it
     * remains today's event until midnight. That keeps documents written before this
     * field existed working rather than silently rolling their dates forward.
     */
    val endMinuteOfDay: Int = 0,
    /**
     * Minutes past midnight when this sitting begins, so 10:00 is 600.
     *
     * Same reasoning as [endMinuteOfDay]: the label says "10:00 AM - 1:00 PM" for a
     * person, and nothing can decide from that when to send a reminder. This is what
     * lets the live stream reminder arrive as the programme starts rather than at some
     * fixed hour of the morning.
     *
     * Zero means "not configured", and a reminder then falls back to the morning.
     */
    val startMinuteOfDay: Int = 0
) {
    val hasEndTime: Boolean
        get() = endMinuteOfDay > 0

    val hasStartTime: Boolean
        get() = startMinuteOfDay > 0

    val hasGenderSplit: Boolean
        get() = maleLimit > 0 || femaleLimit > 0

    fun limitFor(gender: String): Int = when {
        !hasGenderSplit -> limit
        gender == Gender.MALE -> maleLimit
        gender == Gender.FEMALE -> femaleLimit
        else -> limit
    }
}

object Gender {
    const val MALE = "male"
    const val FEMALE = "female"
}
