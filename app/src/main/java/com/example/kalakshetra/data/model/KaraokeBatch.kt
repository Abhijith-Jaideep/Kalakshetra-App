package com.example.kalakshetra.data.model

/**
 * A karaoke practice batch. Members join a batch and pay monthly, so this is a
 * membership rather than a one-off registration.
 *
 * Each batch has its own capacity of [limit] members; the General and Pink batches do
 * not share a pool.
 */
data class KaraokeBatch(
    val id: String = "",
    val name: String = "",
    val timing: String = "",
    val days: String = "",
    val limit: Int = 0,
    val memberCount: Int = 0,
    /** Pink batch is ladies only. */
    val ladiesOnly: Boolean = false
) {
    val seatsRemaining: Int
        get() = (limit - memberCount).coerceAtLeast(0)

    val isFull: Boolean
        get() = limit > 0 && memberCount >= limit
}

object KaraokeBatchType {
    const val GENERAL = "general"
    const val PINK = "pink"
}

/**
 * The two fixed batches. Move to Firestore if timings or capacity need to change
 * without shipping a release.
 */
object KaraokeBatches {

    /** Members allowed in each batch. */
    const val MEMBER_LIMIT_PER_BATCH = 20

    val all = listOf(
        KaraokeBatch(
            id = KaraokeBatchType.GENERAL,
            name = "General Batch",
            timing = "6:00 PM - 9:00 PM",
            days = "Every Tuesday and Friday",
            limit = MEMBER_LIMIT_PER_BATCH,
            ladiesOnly = false
        ),
        KaraokeBatch(
            id = KaraokeBatchType.PINK,
            name = "Pink Batch (Ladies Only)",
            timing = "3:00 PM - 5:00 PM",
            days = "Every Tuesday and Friday",
            limit = MEMBER_LIMIT_PER_BATCH,
            ladiesOnly = true
        )
    )

    fun byId(id: String): KaraokeBatch? = all.firstOrNull { it.id == id }
}
