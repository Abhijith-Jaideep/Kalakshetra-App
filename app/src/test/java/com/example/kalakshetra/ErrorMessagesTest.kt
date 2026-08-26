package com.example.kalakshetra

import com.example.kalakshetra.data.model.ErrorMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Nothing an SDK wrote should ever reach a screen.
 *
 * These used to assert on the English sentences. They cannot any more: the wording
 * moved into strings.xml so it could be translated, and these functions now return
 * resource ids. A plain JVM test has no resources to resolve those against, so what
 * is checked here is the mapping -- which failure gets which message, and which
 * failures must be indistinguishable from each other. The wording itself is now the
 * translators' problem rather than a thing to assert on.
 */
class ErrorMessagesTest {

    @Test
    fun `a bad credential and an unknown account are indistinguishable`() {
        // Telling them apart would answer "does this person have an account here"
        // for anyone who cares to ask.
        assertEquals(
            ErrorMessages.forAuthCode("ERROR_WRONG_PASSWORD"),
            ErrorMessages.forAuthCode("ERROR_USER_NOT_FOUND")
        )
        assertEquals(
            ErrorMessages.forAuthCode("ERROR_WRONG_PASSWORD"),
            ErrorMessages.forAuthCode("ERROR_INVALID_CREDENTIAL")
        )
    }

    @Test
    fun `a bad sign in is not the generic message`() {
        // It has wording of its own; falling back would lose what went wrong.
        assertNotEquals(
            ErrorMessages.GENERIC,
            ErrorMessages.forAuthCode("ERROR_INVALID_CREDENTIAL")
        )
    }

    @Test
    fun `a taken email is its own message, not a sign in failure`() {
        val taken = ErrorMessages.forAuthCode("ERROR_EMAIL_ALREADY_IN_USE")

        assertNotEquals(ErrorMessages.GENERIC, taken)
        assertNotEquals(ErrorMessages.forAuthCode("ERROR_WRONG_PASSWORD"), taken)
    }

    @Test
    fun `an unknown auth code falls back rather than inventing something`() {
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forAuthCode("ERROR_FUTURE_THING"))
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forAuthCode(null))
    }

    @Test
    fun `an unknown firestore code falls back too`() {
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forFirestoreCode("SOMETHING_NEW"))
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forFirestoreCode(null))
    }

    @Test
    fun `being offline reads the same whichever layer noticed`() {
        // Firestore and a plain HTTP call fail differently, but to the person it is
        // the same problem and should say the same thing.
        assertEquals(
            ErrorMessages.forFirestoreCode("UNAVAILABLE"),
            ErrorMessages.forNetwork(UnknownHostException("kalakshetra"))
        )
    }

    @Test
    fun `a timeout reads the same whichever layer noticed`() {
        assertEquals(
            ErrorMessages.forFirestoreCode("DEADLINE_EXCEEDED"),
            ErrorMessages.forNetwork(SocketTimeoutException("timeout"))
        )
    }

    @Test
    fun `network failures are told apart from each other`() {
        val offline = ErrorMessages.forNetwork(UnknownHostException("host"))
        val timeout = ErrorMessages.forNetwork(SocketTimeoutException("timeout"))
        val other = ErrorMessages.forNetwork(IOException("broken pipe"))

        assertNotEquals(offline, timeout)
        assertNotEquals(offline, other)
        assertNotEquals(timeout, other)
    }

    @Test
    fun `something that is not an IO failure is not reported as a network problem`() {
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forNetwork(IllegalStateException()))
        assertEquals(ErrorMessages.GENERIC, ErrorMessages.forNetwork(null))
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
        // Written for a person, and more useful than the generic fallback. This is
        // what lets a backend message through unaltered.
        assertFalse(ErrorMessages.isTechnical("You are already registered for this slot."))
        assertFalse(ErrorMessages.isTechnical("Please select a date that has not passed"))
        assertFalse(ErrorMessages.isTechnical("This slot is full. Please choose another."))
    }
}
