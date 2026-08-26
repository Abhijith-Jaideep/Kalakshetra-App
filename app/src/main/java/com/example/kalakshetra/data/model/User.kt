package com.example.kalakshetra.data.model

/**
 * A registered app user, stored at users/{uid}.
 *
 * Naming note: the membership flag is [karaokeBatchMember], not isKaraokeBatchMember.
 * Kotlin's "is" prefix changes the name Firestore serializes the field under, which
 * silently reads back as false. Same reason [Event] uses `live` and `bookable`.
 */
data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    /** [Gender.MALE] or [Gender.FEMALE]; needed for gender-split event capacity. */
    val gender: String = "",
    val createdAt: Long = System.currentTimeMillis(),

    // Karaoke batch membership
    val karaokeBatchMember: Boolean = false,
    /** [KaraokeBatchType.GENERAL] or [KaraokeBatchType.PINK]. */
    val karaokeBatchId: String = "",
    val admissionFeePaid: Boolean = false,
    val membershipStartedAt: Long = 0L,
    /** When the most recent monthly fee was paid. */
    val lastPaymentAt: Long = 0L,
    /** Derived from [lastPaymentAt]; stored so admins can query upcoming dues. */
    val nextPaymentDueAt: Long = 0L
)
