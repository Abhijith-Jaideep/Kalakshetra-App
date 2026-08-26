package com.example.kalakshetra.data.repository

import com.example.kalakshetra.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings

/**
 * Deletes an account and everything belonging to it.
 *
 * The work happens on the backend, because it has to: the security rules forbid a
 * client from deleting a booking, so nothing in the app can remove its own records.
 *
 * Getting the backend to trust the request is the awkward part, since that endpoint is
 * unauthenticated. A user id alone cannot be enough or knowing somebody's id would be
 * enough to erase them. So the app writes a random token to deletionRequests/{uid}
 * first -- a write only the signed-in owner is allowed to make -- and then quotes it.
 * Firestore's rules do the authenticating; the token is only the receipt.
 */
class AccountDeletionRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    class DeletionException(message: String) : Exception(message)

    /**
     * Clears the user's records. Does not remove the login itself: the caller does
     * that afterwards, so a failure here leaves an account that can still sign in.
     */
    suspend fun deleteEverything() = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid
            ?: throw DeletionException(AppStrings.get(R.string.error_not_signed_in))

        val token = UUID.randomUUID().toString()

        // Bridged by hand rather than pulling in coroutines-play-services for one
        // call. Nothing else in the app awaits a Firestore task.
        suspendCancellableCoroutine<Unit> { continuation ->
            firestore.collection(COLLECTION_REQUESTS)
                .document(uid)
                .set(
                    mapOf(
                        "token" to token,
                        "requestedAt" to System.currentTimeMillis()
                    )
                )
                .addOnSuccessListener { continuation.resume(Unit) }
                .addOnFailureListener { exception ->
                    // Not userMessage(): the shared mapping reads PERMISSION_DENIED as
                    // an unverified email, which is true almost everywhere else in the
                    // app and wrong here. A denial at this point means the rules for
                    // deletionRequests are not published, and telling someone to go and
                    // verify an already-verified email sends them somewhere useless.
                    continuation.resumeWithException(
                        DeletionException(
                            AppStrings.get(R.string.error_deletion_failed)
                        )
                    )
                }
        }

        val reply = post(
            JSONObject()
                .put("action", "deleteAccount")
                .put("userId", uid)
                .put("token", token)
        )

        if (!reply.optBoolean("success")) {
            throw DeletionException(
                reply.optString("error", AppStrings.get(R.string.error_deletion_failed_short))
            )
        }
    }

    private fun post(body: JSONObject): JSONObject {
        val endpoint = BuildConfig.PAYMENTS_ENDPOINT

        if (endpoint.isBlank()) {
            throw DeletionException(
                AppStrings.get(R.string.error_payments_unavailable)
            )
        }

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            // Apps Script replies behind a redirect, and the body only arrives if it
            // is followed.
            instanceFollowRedirects = true
            setRequestProperty("Content-Type", "application/json")
        }

        return try {
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (exception: Exception) {
            throw DeletionException(exception.userMessage())
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val COLLECTION_REQUESTS = "deletionRequests"
        const val TIMEOUT_MILLIS = 30_000
    }
}
