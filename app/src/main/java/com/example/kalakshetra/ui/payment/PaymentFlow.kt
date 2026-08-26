package com.example.kalakshetra.ui.payment

import android.app.Activity
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.repository.PaymentRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.example.kalakshetra.data.repository.userMessage
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings

/**
 * Takes an existing PENDING booking through payment.
 *
 * Shared by the registration screen and by "Pay now" in the profile, because a payment
 * that was abandoned has to be completable later. Without that, an abandoned payment
 * leaves a booking nobody can pay for: the seat is held, and the duplicate check stops
 * the user registering again.
 *
 * Nothing here decides the amount or whether payment succeeded. The backend reads the
 * price from Firestore, and only a signature it can verify confirms the booking.
 */
fun startPaymentFor(
    scope: CoroutineScope,
    activity: Activity?,
    paymentRepository: PaymentRepository,
    booking: Booking,
    onPaid: (Booking) -> Unit,
    onFailed: (String) -> Unit
) {
    if (activity == null) {
        onFailed(AppStrings.get(R.string.error_open_payment))
        return
    }

    scope.launch {
        val order = try {
            paymentRepository.createOrder(booking.bookingId)
        } catch (exception: Exception) {
            onFailed(exception.userMessage())
            return@launch
        }

        RazorpayCheckout.start(
            activity = activity,
            order = order,
            description = booking.programName.ifEmpty { "Kalakshetra booking" },
            customerName = booking.fullName,
            customerPhone = booking.phoneNumber,
            customerEmail = booking.email
        ) { result ->
            when (result) {
                is RazorpayCheckout.Result.Failed -> onFailed(result.message)

                is RazorpayCheckout.Result.Success -> scope.launch {
                    try {
                        paymentRepository.verifyPayment(
                            bookingId = booking.bookingId,
                            orderId = result.orderId,
                            paymentId = result.paymentId,
                            signature = result.signature
                        )

                        onPaid(booking.copy(status = BookingStatus.CONFIRMED))
                    } catch (exception: Exception) {
                        // The money may well have left. reconcileUnpaidBookings() on the
                        // backend confirms these by asking Razorpay directly.
                        onFailed(
                            exception.message
                                ?: AppStrings.get(R.string.error_payment_pending_note)
                        )
                    }
                }
            }
        }
    }
}
