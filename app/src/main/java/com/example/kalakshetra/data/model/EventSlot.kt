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
    val femaleLimit: Int = 0
) {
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
