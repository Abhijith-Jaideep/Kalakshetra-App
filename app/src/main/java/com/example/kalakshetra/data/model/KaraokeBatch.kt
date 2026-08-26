package com.example.kalakshetra.data.model

import androidx.annotation.StringRes
import com.example.kalakshetra.R

/**
 * A karaoke practice batch. Members join a batch and pay monthly, so this is a
 * membership rather than a one-off registration.
 *
 * Each batch has its own capacity of [limit] members; the General and Pink batches do
 * not share a pool.
 */
data class KaraokeBatch(
    val id: String = "",
    /**
     * The English name, stored on a booking so the owner's sheet reads consistently
     * whatever language the member happened to be using. Never shown on screen --
     * [nameRes] is what the app displays.
     */
    val name: String = "",
    @StringRes val nameRes: Int = 0,
    val timing: String = "",
    @StringRes val daysRes: Int = 0,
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
            nameRes = R.string.batch_general,
            // Clock times are digits either way, so they stay as they are.
            timing = "6:00 PM - 9:00 PM",
            daysRes = R.string.batch_days_tue_fri,
            limit = MEMBER_LIMIT_PER_BATCH,
            ladiesOnly = false
        ),
        KaraokeBatch(
            id = KaraokeBatchType.PINK,
            name = "Pink Batch (Ladies Only)",
            nameRes = R.string.batch_pink,
            timing = "3:00 PM - 5:00 PM",
            daysRes = R.string.batch_days_tue_fri,
            limit = MEMBER_LIMIT_PER_BATCH,
            ladiesOnly = true
        )
    )

    fun byId(id: String): KaraokeBatch? = all.firstOrNull { it.id == id }
}
