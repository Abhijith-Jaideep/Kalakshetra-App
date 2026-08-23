package com.example.kalakshetra.data.repository

import com.example.kalakshetra.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Email verification codes, handled by the Apps Script backend.
 *
 * The app never sees the code except as the six digits someone types in. It cannot
 * read one, cannot tell whether a guess was close, and cannot mark an account
 * verified: it asks for a code to be sent, and hands back what was typed.
 */
class OtpRepository {

    class OtpException(message: String) : Exception(message)

    /** Asks the backend to mail a fresh code to the account's registered address. */
    suspend fun sendCode(userId: String): Unit = withContext(Dispatchers.IO) {
        val reply = post(
            JSONObject()
                .put("action", "sendOtp")
                .put("userId", userId)
        )

        if (!reply.optBoolean("success")) {
            throw OtpException(reply.optString("error", "Could not send the code"))
        }
    }

    /**
     * Submits a typed code.
     *
     * Throws with the backend's reason on failure, which distinguishes a wrong code
     * from an expired one from too many attempts. That difference is the whole of
     * what the person needs to know to get unstuck.
     */
    suspend fun verifyCode(userId: String, code: String): Unit = withContext(Dispatchers.IO) {
        val reply = post(
            JSONObject()
                .put("action", "verifyOtp")
                .put("userId", userId)
                .put("code", code)
        )

        if (!reply.optBoolean("success")) {
            throw OtpException(reply.optString("error", "Could not verify the code"))
        }
    }

    private fun post(body: JSONObject): JSONObject {
        val endpoint = BuildConfig.PAYMENTS_ENDPOINT

        if (endpoint.isBlank()) {
            throw OtpException("Verification is not configured. Please contact us.")
        }

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            // Apps Script answers a web app call with a redirect to a script.googleusercontent
            // URL, and the body only arrives if that is followed.
            instanceFollowRedirects = true
            setRequestProperty("Content-Type", "application/json")
        }

        return try {
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val text = connection.inputStream.bufferedReader().use { it.readText() }

            JSONObject(text)
        } catch (exception: Exception) {
            throw OtpException(
                exception.message ?: "Could not reach the verification service"
            )
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 30_000
    }
}
