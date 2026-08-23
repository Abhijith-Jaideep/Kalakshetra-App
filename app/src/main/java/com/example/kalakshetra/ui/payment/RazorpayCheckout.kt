package com.example.kalakshetra.ui.payment

import android.app.Activity
import com.example.kalakshetra.data.repository.PaymentRepository
import com.razorpay.Checkout
import org.json.JSONObject
import com.example.kalakshetra.data.repository.userMessage

/**
 * Bridges Razorpay's Activity-based callbacks back into Compose.
 *
 * The SDK reports the result to whichever Activity implements
 * PaymentResultWithDataListener, not to the caller. MainActivity forwards it here, and
 * this hands it to whoever started the checkout.
 */
object RazorpayCheckout {

    sealed class Result {
        data class Success(
            val orderId: String,
            val paymentId: String,
            val signature: String
        ) : Result()

        /** Covers both a failed payment and the user simply closing the sheet. */
        data class Failed(val message: String) : Result()
    }

    private var pending: ((Result) -> Unit)? = null

    /**
     * Opens the Razorpay sheet for [order]. [onResult] fires once, on whichever way
     * the sheet closes.
     */
    fun start(
        activity: Activity,
        order: PaymentRepository.Order,
        description: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        onResult: (Result) -> Unit
    ) {
        pending = onResult

        val checkout = Checkout()
        checkout.setKeyID(order.keyId)

        val options = JSONObject().apply {
            put("name", "The Kalakshetra")
            put("description", description)
            put("order_id", order.orderId)
            put("amount", order.amountInPaise)
            put("currency", order.currency)
            put("retry", JSONObject().put("enabled", true).put("max_count", 2))

            put(
                "prefill",
                JSONObject().apply {
                    put("name", customerName)
                    put("contact", customerPhone)
                    put("email", customerEmail)
                }
            )
        }

        try {
            checkout.open(activity, options)
        } catch (exception: Exception) {
            deliver(Result.Failed(exception.userMessage()))
        }
    }

    /** Called by MainActivity when Razorpay reports back. */
    fun deliver(result: Result) {
        val callback = pending
        pending = null
        callback?.invoke(result)
    }
}
