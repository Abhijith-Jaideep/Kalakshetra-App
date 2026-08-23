package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.KaraokeRates
import com.example.kalakshetra.data.model.KaraokeMembershipRules
import com.example.kalakshetra.data.model.Pricing
import com.example.kalakshetra.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Karaoke batch membership.
 *
 * The app never grants membership itself. Joining and paying both create a PENDING
 * booking, exactly like an event registration, and an admin confirms it once the money
 * has actually arrived. That gives every rupee a record that can be reconciled against
 * a bank statement, and means a tampered client cannot award itself free membership.
 *
 * Membership state on the user document is written only by an admin.
 */
class MembershipRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Records a request to join [batchId], with the joining fee the user says they paid.
     *
     * [includeAdmission] should be false for someone who has paid the admission fee
     * before, so a returning member is not charged it twice.
     */
    fun requestMembership(
        batchId: String,
        batchName: String,
        fullName: String,
        phoneNumber: String,
        paymentDate: String,
        includeAdmission: Boolean,
        /** Read from Firestore by the caller, so the amount matches what the rules check. */
        rates: KaraokeRates,
        onSuccess: (Booking) -> Unit,
        onError: (String) -> Unit
    ) {
        val totalAmount = rates.joiningTotal(includesAdmission = includeAdmission)

        createMembershipBooking(
            bookingType = BookingType.KARAOKE_MEMBERSHIP,
            batchId = batchId,
            batchName = batchName,
            fullName = fullName,
            phoneNumber = phoneNumber,
            paymentDate = paymentDate,
            totalAmount = totalAmount,
            includesAdmissionFee = includeAdmission,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    /** Records a monthly fee payment for an existing member. */
    fun recordMonthlyPayment(
        batchId: String,
        batchName: String,
        fullName: String,
        phoneNumber: String,
        paymentDate: String,
        rates: KaraokeRates,
        onSuccess: (Booking) -> Unit,
        onError: (String) -> Unit
    ) {
        createMembershipBooking(
            bookingType = BookingType.KARAOKE_MONTHLY,
            batchId = batchId,
            batchName = batchName,
            fullName = fullName,
            phoneNumber = phoneNumber,
            paymentDate = paymentDate,
            totalAmount = rates.monthlyFee,
            includesAdmissionFee = false,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    private fun createMembershipBooking(
        bookingType: String,
        batchId: String,
        batchName: String,
        fullName: String,
        phoneNumber: String,
        paymentDate: String,
        totalAmount: Int,
        includesAdmissionFee: Boolean,
        onSuccess: (Booking) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("You must be logged in")
            return
        }

        val bookingRef = firestore.collection(COLLECTION_BOOKINGS).document()

        val booking = Booking(
            bookingId = bookingRef.id,
            userId = uid,
            bookingType = bookingType,
            // The sign-in address, so Razorpay has somewhere to send the receipt.
            // Nothing asks a member to type an email, so without this it is blank.
            email = auth.currentUser?.email.orEmpty(),
            fullName = fullName,
            phoneNumber = phoneNumber,
            paymentDate = paymentDate,
            // Fees include GST, so the amount charged is the fee itself.
            totalAmount = totalAmount,
            gstAmount = Pricing.gstComponentOf(totalAmount),
            baseAmount = Pricing.netOf(totalAmount),
            status = BookingStatus.PENDING,
            batchId = batchId,
            includesAdmissionFee = includesAdmissionFee,
            programName = batchName
        )

        bookingRef
            .set(booking)
            .addOnSuccessListener { onSuccess(booking) }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to submit payment")
            }
    }

    /**
     * The user's most recent membership payment that is still awaiting confirmation,
     * or null when there is none.
     */
    fun getPendingMembershipBooking(
        onSuccess: (Booking?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("You must be logged in")
            return
        }

        firestore.collection(COLLECTION_BOOKINGS)
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { snapshot ->
                val pending = snapshot.toObjects(Booking::class.java)
                    .filter {
                        it.status == BookingStatus.PENDING &&
                            (it.bookingType == BookingType.KARAOKE_MEMBERSHIP ||
                                it.bookingType == BookingType.KARAOKE_MONTHLY)
                    }
                    .maxByOrNull { it.createdAt }

                onSuccess(pending)
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load membership status")
            }
    }

    /**
     * How many members a batch currently has.
     *
     * NOTE: under the current security rules a normal user cannot read other users'
     * documents, so this only succeeds for an admin. The join screen therefore treats a
     * failure here as "unknown" rather than blocking. Replace with a public counter
     * document per batch when capacity needs to be enforced in the app.
     */
    fun getBatchMemberCount(
        batchId: String,
        onSuccess: (Int) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_USERS)
            .whereEqualTo("karaokeBatchMember", true)
            .whereEqualTo("karaokeBatchId", batchId)
            .get()
            .addOnSuccessListener { snapshot -> onSuccess(snapshot.size()) }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load batch")
            }
    }

    /**
     * Drops every member whose grace period has expired. An admin action: the security
     * rules stop a normal user running it.
     */
    fun removeLapsedMemberships(
        onComplete: (removed: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_USERS)
            .whereEqualTo("karaokeBatchMember", true)
            .get()
            .addOnSuccessListener { snapshot ->
                val lapsed = snapshot.documents.mapNotNull { document ->
                    val user = document.toObject(User::class.java)
                    if (user != null && KaraokeMembershipRules.shouldRemove(user)) {
                        document.id
                    } else {
                        null
                    }
                }

                if (lapsed.isEmpty()) {
                    onComplete(0)
                    return@addOnSuccessListener
                }

                val batch = firestore.batch()

                lapsed.forEach { id ->
                    batch.update(
                        firestore.collection(COLLECTION_USERS).document(id),
                        mapOf(
                            "karaokeBatchMember" to false,
                            "karaokeBatchId" to "",
                            "nextPaymentDueAt" to 0L
                        )
                    )
                }

                batch.commit()
                    .addOnSuccessListener { onComplete(lapsed.size) }
                    .addOnFailureListener { exception ->
                        onError(exception.message ?: "Failed to remove lapsed memberships")
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load memberships")
            }
    }

    companion object {
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_BOOKINGS = "bookings"
    }
}

