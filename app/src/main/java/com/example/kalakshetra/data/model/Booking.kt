package com.example.kalakshetra.data.model

data class Booking(
    val bookingId: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phoneNumber: String = "",
    val bookingType: String = "",
    val programName: String = "",
    val selectedTimeSlot: String = "",
    val paymentDate: String = "",
    val baseAmount: Int = 0,
    val gstAmount: Int = 0,
    val totalAmount: Int = 0,
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis()
)
