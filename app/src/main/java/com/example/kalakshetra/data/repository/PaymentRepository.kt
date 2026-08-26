package com.example.kalakshetra.data.repository

import com.example.kalakshetra.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings

/**
 * Talks to the Apps Script payment backend.
 *
 * The app never decides what anything costs and never decides whether a payment
 * succeeded. It asks the backend to create an order for a booking, and afterwards hands
 * the backend what Razorpay gave it so the signature can be checked against the key
 * secret. The secret is not in this app and cannot be.
 */
class PaymentRepository {

    data class Order(
        val orderId: String,
        val amountInPaise: Int,
        val currency: String,
        val keyId: String
    )

    class PaymentException(message: String) : Exception(message)

    /** Asks the backend to open a Razorpay order for this booking. */
    suspend fun createOrder(bookingId: String): Order = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("action", "createOrder")
            .put("bookingId", bookingId)

        val reply = post(body)

        if (!reply.optBoolean("success")) {
            throw PaymentException(reply.optString("error", AppStrings.get(R.string.error_start_payment)))
        }

        Order(
            orderId = reply.getString("orderId"),
            amountInPaise = reply.getInt("amount"),
            currency = reply.optString("currency", "INR"),
            // Prefer the backend's key so the two can never drift apart.
            keyId = reply.optString("keyId").ifEmpty { BuildConfig.RAZORPAY_KEY_ID }
        )
    }

    /**
     * Hands the signed payment result back for verification. The booking is only
     * confirmed if the backend agrees the signature is genuine.
     */
    suspend fun verifyPayment(
        bookingId: String,
        orderId: String,
        paymentId: String,
        signature: String
    ): Boolean = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("action", "verifyPayment")
            .put("bookingId", bookingId)
            .put("razorpay_order_id", orderId)
            .put("razorpay_payment_id", paymentId)
            .put("razorpay_signature", signature)

        val reply = post(body)

        if (!reply.optBoolean("success")) {
            throw PaymentException(reply.optString("error", AppStrings.get(R.string.error_verify_payment)))
        }

        true
    }

    private fun post(body: JSONObject): JSONObject {
        val endpoint = BuildConfig.PAYMENTS_ENDPOINT

        if (endpoint.isBlank()) {
            // Misconfiguration rather than anything the person did, so it says who to
            // tell. The fix is paymentsEndpoint in local.properties.
            throw PaymentException(
                AppStrings.get(R.string.error_payments_unavailable)
            )
        }

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 20_000
            // Apps Script answers with a redirect to the script's content URL, and the
            // JSON reply is behind it.
            instanceFollowRedirects = true
            setRequestProperty("Content-Type", "application/json")
        }

        try {
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (text.isBlank()) {
                throw PaymentException(
                    AppStrings.get(R.string.error_payment_no_response)
                )
            }

            return JSONObject(text)
        } catch (exception: PaymentException) {
            throw exception
        } catch (exception: Exception) {
            // A dropped connection or a reply that is not JSON. Either way the raw
            // text is no use to anyone holding a phone.
            throw PaymentException(exception.userMessage())
        } finally {
            connection.disconnect()
        }
    }
}
