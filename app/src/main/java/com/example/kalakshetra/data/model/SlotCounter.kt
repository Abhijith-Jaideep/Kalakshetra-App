package com.example.kalakshetra.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Live seat count for one slot of one occurrence of an event.
 *
 * The document id encodes the date, so every occurrence gets its own counter and a
 * weekly event automatically starts from zero each week. Nothing has to reset anything:
 * next Sunday is simply a different document that does not exist yet.
 *
 * Stored in the "eventCounters" collection.
 */
data class SlotCounter(
    val eventId: String = "",
    val slotId: String = "",
    /** yyyyMMdd of the occurrence, for reading in the console. */
    val eventDate: String = "",
    val eventDateMillis: Long = 0L,
    val count: Int = 0,
    val maleCount: Int = 0,
    val femaleCount: Int = 0
) {
    companion object {

        /**
         * Deterministic id: the same event, date and slot always map to the same
         * document, which is what makes the transaction safe against two people
         * booking the last seat at once.
         */
        fun idFor(eventId: String, eventDateMillis: Long, slotId: String): String =
            "${eventId}_${dateKey(eventDateMillis)}_$slotId"

        fun dateKey(eventDateMillis: Long): String =
            SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(eventDateMillis))
    }
}
