package com.example.kalakshetra.data.model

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
 * Every message here says what happened and, where there is one, what to do about it.
 * None of them name a service, a status code, or a field.
 */
object ErrorMessages {

    const val GENERIC = "Something went wrong. Please try again."

    private const val NO_CONNECTION =
        "No internet connection. Check your network and try again."

    private const val TIMED_OUT = "That took too long. Please try again."

    /**
     * Deliberately identical for a wrong password and an unknown account.
     *
     * Distinguishing them would tell anyone who asks whether a given email has an
     * account here, and Firebase itself now returns one code for both.
     */
    private const val BAD_SIGN_IN = "Email or password is incorrect."

    /** Maps a FirebaseAuthException error code. */
    fun forAuthCode(code: String?): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "That email address does not look right."

        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_USER_NOT_FOUND" -> BAD_SIGN_IN

        "ERROR_USER_DISABLED" ->
            "This account has been disabled. Please contact us."

        "ERROR_EMAIL_ALREADY_IN_USE",
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            "An account already exists with this email. Try logging in instead."

        "ERROR_WEAK_PASSWORD" ->
            "Please choose a password of at least 6 characters."

        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts. Please wait a few minutes and try again."

        "ERROR_REQUIRES_RECENT_LOGIN" ->
            "Please log out and log in again to do that."

        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Signing in is not available right now. Please contact us."

        "ERROR_NETWORK_REQUEST_FAILED" -> NO_CONNECTION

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
    fun forFirestoreCode(code: String?): String = when (code) {
        "PERMISSION_DENIED" ->
            "This could not be saved. If you have just signed up, verify your email " +
                "from your profile first."

        "UNAVAILABLE" -> NO_CONNECTION

        "DEADLINE_EXCEEDED" -> TIMED_OUT

        "NOT_FOUND" -> "That is no longer available."

        "ALREADY_EXISTS" -> "That has already been taken."

        "UNAUTHENTICATED" -> "Please log in again."

        "RESOURCE_EXHAUSTED" ->
            "Things are busy right now. Please try again in a moment."

        "CANCELLED", "ABORTED" -> "That did not finish. Please try again."

        else -> GENERIC
    }

    /** Maps the exceptions a plain HTTP call throws. */
    fun forNetwork(throwable: Throwable?): String = when (throwable) {
        is UnknownHostException -> NO_CONNECTION
        is SocketTimeoutException -> TIMED_OUT
        is IOException -> "Could not connect. Check your internet and try again."
        else -> GENERIC
    }

    /**
     * Whether a message looks like it came from an SDK rather than from us.
     *
     * Used where a message may already be one of ours -- the backend returns its own
     * wording for a wrong verification code, and that is worth keeping -- but might
     * equally be a raw exception that should not reach anyone.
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

    /**
     * The message to show for anything, when nothing more specific is known.
     *
     * Keeps [fallback] only if it reads like something a person wrote.
     */
    fun readable(fallback: String?): String =
        if (isTechnical(fallback)) GENERIC else fallback!!
}
