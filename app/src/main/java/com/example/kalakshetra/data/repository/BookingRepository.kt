package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.Booking
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BookingRepository {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun createBooking(
        booking: Booking,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("You must be logged in to create a booking")
            return
        }

        val bookingRef = firestore
            .collection("bookings")
            .document()

        val finalBooking = booking.copy(
            bookingId = bookingRef.id,
            userId = uid
        )

        bookingRef
            .set(finalBooking)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to create booking")
            }
    }
}