package com.example.kalakshetra.data.repository

import android.util.Log
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.EventSlot
import com.example.kalakshetra.data.model.Gender
import com.example.kalakshetra.data.model.SlotCounter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings

class BookingRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    class SlotFullException(message: String) : Exception(message)

    class AlreadyRegisteredException(message: String) : Exception(message)

    /**
     * Which slots of this occurrence the user has already registered for, keyed by
     * slot id. Used to mark those slots in the form; the transaction is what actually
     * prevents a duplicate.
     */
    fun getExistingRegistrations(
        eventId: String,
        eventDateMillis: Long,
        slotIds: List<String>,
        onSuccess: (Map<String, Booking>) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError(AppStrings.get(R.string.error_must_be_logged_in))
            return
        }

        if (slotIds.isEmpty()) {
            onSuccess(emptyMap())
            return
        }

        val dateKey = SlotCounter.dateKey(eventDateMillis)

        // Fetched one document at a time rather than with a whereIn query.
        //
        // The bookings read rule is `resource.data.userId == request.auth.uid`. Firestore
        // evaluates a QUERY against its filters, not its results, so a query that does
        // not itself filter on userId is rejected outright — even though every document
        // it could return belongs to this user. A direct document get is evaluated
        // against the actual document, so the same rule passes.
        val found = mutableMapOf<String, Booking>()
        var remaining = slotIds.size

        slotIds.forEach { slotId ->
            val bookingId = Booking.registrationIdFor(
                userId = uid,
                eventId = eventId,
                eventDateKey = dateKey,
                slotId = slotId
            )

            firestore.collection(COLLECTION_BOOKINGS)
                .document(bookingId)
                .get()
                .addOnCompleteListener { task ->
                    if (task.isSuccessful && task.result?.exists() == true) {
                        try {
                            task.result?.toObject(Booking::class.java)?.let {
                                found[slotId] = it
                            }
                        } catch (exception: Exception) {
                            Log.w(TAG, "Bad existing booking '$bookingId'", exception)
                        }
                    }

                    remaining--

                    if (remaining == 0) {
                        onSuccess(found.toMap())
                    }
                }
        }
    }

    /**
     * Registers for one slot of one occurrence of an event, reserving a seat.
     *
     * The seat count and the booking are written in a single Firestore transaction, so
     * two people tapping Confirm at the same moment cannot both take the last seat:
     * whichever transaction commits second sees the updated count and retries or fails.
     *
     * The counter document is keyed by event, date and slot, so each occurrence has its
     * own count. Next Sunday is a different document that does not exist yet, which is
     * how capacity resets itself with no scheduled job.
     *
     * The seat is held while the booking is still `pending`. See [releaseSeat] for
     * giving it back when a booking is rejected or a payment is abandoned.
     */
    fun registerForEvent(
        booking: Booking,
        slotId: String,
        slot: EventSlot,
        onSuccess: (Booking) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError(AppStrings.get(R.string.error_must_be_logged_in))
            return
        }

        val bookingId = Booking.registrationIdFor(
            userId = uid,
            eventId = booking.eventId,
            eventDateKey = SlotCounter.dateKey(booking.eventDateMillis),
            slotId = slotId
        )

        val bookingRef = firestore.collection(COLLECTION_BOOKINGS).document(bookingId)

        val finalBooking = booking.copy(
            bookingId = bookingId,
            userId = uid,
            slotId = slotId,
            status = BookingStatus.PENDING,
            email = emailForReceipt(booking)
        )

        val counterId = SlotCounter.idFor(
            eventId = finalBooking.eventId,
            eventDateMillis = finalBooking.eventDateMillis,
            slotId = slotId
        )

        val counterRef = firestore.collection(COLLECTION_COUNTERS).document(counterId)

        firestore.runTransaction { transaction ->
            // Every read must happen before any write inside a transaction.
            val existing = transaction.get(bookingRef)
            val snapshot = transaction.get(counterRef)

            if (existing.exists()) {
                throw AlreadyRegisteredException(
                    AppStrings.get(R.string.error_already_registered_slot)
                )
            }

            val count = snapshot.getLong("count")?.toInt() ?: 0
            val maleCount = snapshot.getLong("maleCount")?.toInt() ?: 0
            val femaleCount = snapshot.getLong("femaleCount")?.toInt() ?: 0

            if (slot.limit > 0 && count >= slot.limit) {
                throw SlotFullException(AppStrings.get(R.string.error_slot_full))
            }

            if (slot.hasGenderSplit) {
                val taken = if (finalBooking.gender == Gender.FEMALE) femaleCount else maleCount
                val allowed = slot.limitFor(finalBooking.gender)

                if (allowed > 0 && taken >= allowed) {
                    throw SlotFullException(
                        AppStrings.get(R.string.error_no_places_for_category)
                    )
                }
            }

            val updated = SlotCounter(
                eventId = finalBooking.eventId,
                slotId = slotId,
                eventDate = SlotCounter.dateKey(finalBooking.eventDateMillis),
                eventDateMillis = finalBooking.eventDateMillis,
                count = count + 1,
                maleCount = if (finalBooking.gender == Gender.MALE) maleCount + 1 else maleCount,
                femaleCount =
                    if (finalBooking.gender == Gender.FEMALE) femaleCount + 1 else femaleCount
            )

            transaction.set(counterRef, updated)
            transaction.set(bookingRef, finalBooking)

            finalBooking
        }
            .addOnSuccessListener { onSuccess(finalBooking) }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    /**
     * Current seat counts for every slot of one occurrence, so the form can show what
     * is left. Advisory only: the transaction above is what actually enforces capacity.
     */
    fun getSlotCounts(
        eventId: String,
        eventDateMillis: Long,
        slotIds: List<String>,
        onSuccess: (Map<String, SlotCounter>) -> Unit,
        onError: (String) -> Unit
    ) {
        if (slotIds.isEmpty()) {
            onSuccess(emptyMap())
            return
        }

        val ids = slotIds.map { SlotCounter.idFor(eventId, eventDateMillis, it) }

        firestore.collection(COLLECTION_COUNTERS)
            // FieldPath.documentId() rather than the literal "__name__": the string
            // form is not a valid field name and the query fails at runtime.
            .whereIn(FieldPath.documentId(), ids)
            .get()
            .addOnSuccessListener { snapshot ->
                val counters = snapshot.documents.mapNotNull { document ->
                    try {
                        document.toObject(SlotCounter::class.java)
                    } catch (exception: Exception) {
                        Log.w(TAG, "Skipping bad counter '${document.id}'", exception)
                        null
                    }
                }

                onSuccess(counters.associateBy { it.slotId })
            }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    /**
     * Gives a held seat back. Intended for an admin rejecting a booking, or for
     * releasing a seat when a payment is abandoned once a gateway is in place.
     */
    fun releaseSeat(
        booking: Booking,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val counterId = SlotCounter.idFor(
            eventId = booking.eventId,
            eventDateMillis = booking.eventDateMillis,
            slotId = booking.slotId
        )

        val counterRef = firestore.collection(COLLECTION_COUNTERS).document(counterId)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(counterRef)

            if (!snapshot.exists()) {
                return@runTransaction null
            }

            val count = snapshot.getLong("count")?.toInt() ?: 0
            val maleCount = snapshot.getLong("maleCount")?.toInt() ?: 0
            val femaleCount = snapshot.getLong("femaleCount")?.toInt() ?: 0

            transaction.update(
                counterRef,
                mapOf(
                    "count" to (count - 1).coerceAtLeast(0),
                    "maleCount" to
                        if (booking.gender == Gender.MALE) {
                            (maleCount - 1).coerceAtLeast(0)
                        } else {
                            maleCount
                        },
                    "femaleCount" to
                        if (booking.gender == Gender.FEMALE) {
                            (femaleCount - 1).coerceAtLeast(0)
                        } else {
                            femaleCount
                        }
                )
            )

            null
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    /**
     * Every booking made by the signed-in user, newest first.
     *
     * The sort happens in memory rather than in the query: ordering by createdAt
     * alongside the userId filter would need a composite Firestore index, and a single
     * user has few enough bookings that it is not worth one.
     */
    fun getUserBookings(
        onSuccess: (List<Booking>) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError(AppStrings.get(R.string.error_must_be_logged_in))
            return
        }

        firestore.collection(COLLECTION_BOOKINGS)
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val bookings = snapshot.documents.mapNotNull { document ->
                    try {
                        document.toObject(Booking::class.java)
                    } catch (exception: Exception) {
                        Log.w(TAG, "Skipping bad booking '${document.id}'", exception)
                        null
                    }
                }

                onSuccess(bookings.sortedByDescending { it.createdAt })
            }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    /** For bookings with no seat to reserve, such as studio hire. */
    fun createBooking(
        booking: Booking,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError(AppStrings.get(R.string.error_must_be_logged_in))
            return
        }

        val bookingRef = firestore.collection(COLLECTION_BOOKINGS).document()

        val finalBooking = booking.copy(
            bookingId = bookingRef.id,
            userId = uid,
            email = emailForReceipt(booking)
        )

        bookingRef
            .set(finalBooking)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    /**
     * The address a receipt can be sent to.
     *
     * Filled here rather than on each form because it is the sign-in address, not
     * something anyone types: only the studio booking form asks for an email at all,
     * and registrations were reaching Razorpay with a blank one, which is an emailed
     * receipt nobody could ever receive.
     *
     * A value already on the booking wins, so the studio form's own field still
     * applies when someone books on behalf of an organisation.
     */
    private fun emailForReceipt(booking: Booking): String =
        booking.email.ifBlank { auth.currentUser?.email.orEmpty() }

    companion object {
        private const val TAG = "BookingRepository"
        private const val COLLECTION_BOOKINGS = "bookings"
        private const val COLLECTION_COUNTERS = "eventCounters"
    }
}
