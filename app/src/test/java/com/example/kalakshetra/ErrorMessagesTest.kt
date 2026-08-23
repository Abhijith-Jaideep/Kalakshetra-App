package com.example.kalakshetra

import com.example.kalakshetra.data.model.ErrorMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Nothing an SDK wrote should ever reach a screen.
 *
 * These check the two halves of that: known failures get wording someone can act on,
 * and unknown ones fall back rather than leaking whatever the exception said.
 */
class ErrorMessagesTest {

    @Test
    fun `a wrong password does not mention credentials being malformed`() {
        val message = ErrorMessages.forAuthCode("ERROR_INVALID_CREDENTIAL")

        assertEquals("Email or password is incorrect.", message)
    }

    @Test
    fun `a wrong password and an unknown account are indistinguishable`() {
        // Telling them apart would answer "does this person have an account here"
        // for anyone who asks.
        assertEquals(
            ErrorMessages.forAuthCode("ERROR_WRONG_PASSWORD"),
            ErrorMessages.forAuthCode("ERROR_USER_NOT_FOUND")
        )
    }

    @Test
    fun `signing up with a taken email suggests logging in`() {
        val message = ErrorMessages.forAuthCode("ERROR_EMAIL_ALREADY_IN_USE")

        assertTrue(message.contains("logging in"))
    }

    @Test
    fun `an unknown auth code falls back rather than inventing something`() {
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forAuthCode("ERROR_FUTURE_THING"))
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forAuthCode(null))
    }

    @Test
    fun `a denied write points at verification rather than blaming the person`() {
        val message = ErrorMessages.forFirestoreCode("PERMISSION_DENIED")

        assertTrue(message.contains("verify your email"))
        assertFalse(message.contains("PERMISSION"))
    }

    @Test
    fun `being offline reads the same whichever layer noticed`() {
        assertEquals(
            ErrorMessages.forFirestoreCode("UNAVAILABLE"),
            ErrorMessages.forNetwork(UnknownHostException("kalakshetra"))
        )
    }

    @Test
    fun `network failures are told apart from each other`() {
        val offline = ErrorMessages.forNetwork(UnknownHostException("host"))
        val timeout = ErrorMessages.forNetwork(SocketTimeoutException("timeout"))
        val other = ErrorMessages.forNetwork(IOException("broken pipe"))

        assertTrue(offline.contains("No internet"))
        assertTrue(timeout.contains("too long"))
        assertTrue(other.contains("Could not connect"))
    }

    @Test
    fun `sdk wording is recognised as unfit to show`() {
        assertTrue(
            ErrorMessages.isTechnical(
                "The supplied auth credential is incorrect, malformed or has expired."
            )
        )
        assertTrue(ErrorMessages.isTechnical("com.google.firebase.FirebaseException: x"))
        assertTrue(ErrorMessages.isTechnical("PERMISSION_DENIED: Missing permissions"))
        assertTrue(ErrorMessages.isTechnical("java.net.SocketTimeoutException"))
        assertTrue(ErrorMessages.isTechnical(null))
        assertTrue(ErrorMessages.isTechnical("   "))
    }

    @Test
    fun `our own wording is kept`() {
        // Written for a person, and more useful than the generic fallback.
        assertFalse(ErrorMessages.isTechnical("That code is not right. 3 attempts left."))
        assertFalse(ErrorMessages.isTechnical("You are already registered for this slot."))
        assertFalse(ErrorMessages.isTechnical("Please select a date that has not passed"))
    }

    @Test
    fun `readable keeps ours and replaces theirs`() {
        assertEquals(
            "You are already registered for this slot.",
            ErrorMessages.readable("You are already registered for this slot.")
        )
        assertEquals(
            ErrorMessages.GENERIC,
            ErrorMessages.readable("com.google.android.gms.tasks.RuntimeExecutionException")
        )
    }

    @Test
    fun `no message offers a code or a class name`() {
        val everything = listOf(
            ErrorMessages.GENERIC,
            ErrorMessages.forAuthCode("ERROR_INVALID_CREDENTIAL"),
            ErrorMessages.forAuthCode("ERROR_TOO_MANY_REQUESTS"),
            ErrorMessages.forFirestoreCode("PERMISSION_DENIED"),
            ErrorMessages.forFirestoreCode("UNAVAILABLE"),
            ErrorMessages.forNetwork(IOException())
        )

        everything.forEach { message ->
            assertFalse("leaks a code: $message", message.contains("ERROR_"))
            assertFalse("leaks a class: $message", message.contains("Exception"))
            assertTrue("not a sentence: $message", message.endsWith("."))
        }
    }
}
