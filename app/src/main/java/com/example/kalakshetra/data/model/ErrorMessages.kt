package com.example.kalakshetra.data.model

import androidx.annotation.StringRes
import com.example.kalakshetra.R
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Turns the errors Firebase and the network produce into something a person can act on.
 *
 * Raw messages leak straight through otherwise, and they are written for whoever wrote
 * the SDK: "The supplied auth credential is incorrect, malformed or has expired" means
 * the password was wrong. Someone reading that on a phone learns nothing about what to
 * do next, and it looks like the app is broken rather than like they mistyped.
 *
 * Everything here returns a string resource rather than text. Deciding the words in
 * this layer would fix them in English before they ever reached a screen, and the app
 * has to be able to say all of this in Malayalam too.
 */
object ErrorMessages {

    @StringRes
    val GENERIC = R.string.error_generic

    /**
     * Deliberately identical for a wrong password and an unknown account.
     *
     * Distinguishing them would tell anyone who asks whether a given email has an
     * account here, and Firebase itself now returns one code for both.
     */
    @StringRes
    private val BAD_SIGN_IN = R.string.error_bad_sign_in

    /** Maps a FirebaseAuthException error code. */
    @StringRes
    fun forAuthCode(code: String?): Int = when (code) {
        "ERROR_INVALID_EMAIL" -> R.string.error_email_looks_wrong

        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_USER_NOT_FOUND" -> BAD_SIGN_IN

        "ERROR_USER_DISABLED" -> R.string.error_account_disabled

        "ERROR_EMAIL_ALREADY_IN_USE",
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> R.string.error_email_in_use

        "ERROR_WEAK_PASSWORD" -> R.string.error_weak_password

        "ERROR_TOO_MANY_REQUESTS" -> R.string.error_too_many_attempts

        "ERROR_REQUIRES_RECENT_LOGIN" -> R.string.error_needs_recent_login

        "ERROR_OPERATION_NOT_ALLOWED" -> R.string.error_signin_unavailable

        "ERROR_NETWORK_REQUEST_FAILED" -> R.string.error_no_connection

        else -> GENERIC
    }

    /**
     * Maps a FirebaseFirestoreException code.
     *
     * PERMISSION_DENIED is the interesting one. In this app it almost always means an
     * unverified account rather than anything sinister, because the rules require a
     * verified email before a booking can be written, so the message says so rather
     * than accusing anyone of anything.
     */
    @StringRes
    fun forFirestoreCode(code: String?): Int = when (code) {
        "PERMISSION_DENIED" -> R.string.error_permission_denied

        "UNAVAILABLE" -> R.string.error_no_connection

        "DEADLINE_EXCEEDED" -> R.string.error_timed_out

        "NOT_FOUND" -> R.string.error_not_found

        "ALREADY_EXISTS" -> R.string.error_already_exists

        "UNAUTHENTICATED" -> R.string.error_log_in_again

        "RESOURCE_EXHAUSTED" -> R.string.error_busy

        "CANCELLED", "ABORTED" -> R.string.error_did_not_finish

        else -> GENERIC
    }

    /** Maps the exceptions a plain HTTP call throws. */
    @StringRes
    fun forNetwork(throwable: Throwable?): Int = when (throwable) {
        is UnknownHostException -> R.string.error_no_connection
        is SocketTimeoutException -> R.string.error_timed_out
        is IOException -> R.string.error_could_not_connect
        else -> GENERIC
    }

    /**
     * Whether a message looks like it came from an SDK rather than from a person.
     *
     * Used where a message may already be readable -- the OTP backend returns its own
     * wording for a wrong code, and that is worth keeping -- but might equally be a raw
     * exception that should not reach anyone.
     */
    fun isTechnical(message: String?): Boolean {
        if (message.isNullOrBlank()) return true

        val markers = listOf(
            "com.google", "firebase", "exception", "null", "http", "status code",
            "auth credential", "malformed", "internal error", "grpc", "stacktrace",
            "failed to connect", "unable to resolve host", "socket", "timeout ms",
            "permission_denied", "unavailable", "deadline_exceeded", "[", "{"
        )

        val lower = message.lowercase()

        return markers.any { lower.contains(it) }
    }
}
