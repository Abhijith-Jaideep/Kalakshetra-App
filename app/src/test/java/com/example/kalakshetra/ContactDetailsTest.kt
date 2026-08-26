package com.example.kalakshetra

import com.example.kalakshetra.data.model.EmailAddress
import com.example.kalakshetra.data.model.PhoneNumber
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberTest {

    @Test
    fun `a plain ten digit mobile is valid`() {
        assertTrue(PhoneNumber.isValid("9400354882"))
    }

    @Test
    fun `every allowed leading digit is accepted`() {
        assertTrue(PhoneNumber.isValid("6000000000"))
        assertTrue(PhoneNumber.isValid("7000000000"))
        assertTrue(PhoneNumber.isValid("8000000000"))
        assertTrue(PhoneNumber.isValid("9000000000"))
    }

    @Test
    fun `landline and old prefixes are rejected`() {
        assertFalse(PhoneNumber.isValid("0000000000"))
        assertFalse(PhoneNumber.isValid("1234567890"))
        assertFalse(PhoneNumber.isValid("4842345678"))
        assertFalse(PhoneNumber.isValid("5000000000"))
    }

    @Test
    fun `the country code is stripped in the forms people type it`() {
        assertEquals("9400354882", PhoneNumber.normalise("+91 9400354882"))
        assertEquals("9400354882", PhoneNumber.normalise("+919400354882"))
        assertEquals("9400354882", PhoneNumber.normalise("919400354882"))
        assertEquals("9400354882", PhoneNumber.normalise("0 9400354882"))
    }

    @Test
    fun `numbers written with spaces brackets and dashes are accepted`() {
        assertTrue(PhoneNumber.isValid("94003 54882"))
        assertTrue(PhoneNumber.isValid("94003-54882"))
        assertTrue(PhoneNumber.isValid("(+91) 94003 54882"))
    }

    @Test
    fun `too few and too many digits are rejected`() {
        assertFalse(PhoneNumber.isValid("940035488"))
        assertFalse(PhoneNumber.isValid("94003548821"))
    }

    @Test
    fun `a foreign number is rejected rather than trimmed into a valid one`() {
        // +1 415 555 0132 must not be salvaged by dropping digits until it fits.
        assertFalse(PhoneNumber.isValid("+1 415 555 0132"))
    }

    @Test
    fun `blank input asks for a number rather than complaining about its shape`() {
        // errorFor returns a string resource id, not a sentence, so what can be
        // checked here is which message was chosen rather than how it is worded.
        assertEquals(R.string.error_enter_phone, PhoneNumber.errorFor("  "))
    }

    @Test
    fun `a wrong leading digit is reported differently from a wrong length`() {
        assertEquals(R.string.error_phone_prefix, PhoneNumber.errorFor("5000000000"))
        assertEquals(R.string.error_phone_length, PhoneNumber.errorFor("94003"))

        // The distinction is the point: "too short" and "cannot start with 5" send
        // someone to different corrections.
        assertNotEquals(PhoneNumber.errorFor("5000000000"), PhoneNumber.errorFor("94003"))
    }

    @Test
    fun `a valid number has no error`() {
        assertNull(PhoneNumber.errorFor("+91 94003 54882"))
    }
}

class EmailAddressTest {

    @Test
    fun `ordinary addresses are valid`() {
        assertTrue(EmailAddress.isValid("abhijithjaideep176@gmail.com"))
        assertTrue(EmailAddress.isValid("a.b+tag@sub.domain.co.in"))
        assertTrue(EmailAddress.isValid("someone@kalakshetra.org"))
    }

    @Test
    fun `malformed addresses are rejected`() {
        assertFalse(EmailAddress.isValid("notanemail"))
        assertFalse(EmailAddress.isValid("missing@domain"))
        assertFalse(EmailAddress.isValid("@nolocalpart.com"))
        assertFalse(EmailAddress.isValid("two@@at.com"))
        assertFalse(EmailAddress.isValid("spaces in@name.com"))
        assertFalse(EmailAddress.isValid("trailingdot@domain."))
    }

    @Test
    fun `surrounding whitespace does not make an address invalid`() {
        assertTrue(EmailAddress.isValid("  someone@gmail.com  "))
    }

    @Test
    fun `disposable domains are recognised whatever the casing`() {
        assertTrue(EmailAddress.isDisposable("someone@mailinator.com"))
        assertTrue(EmailAddress.isDisposable("Someone@MAILINATOR.com"))
        assertFalse(EmailAddress.isDisposable("someone@gmail.com"))
    }

    @Test
    fun `a disposable address is rejected even though it is well formed`() {
        val address = "someone@yopmail.com"

        assertTrue(EmailAddress.isValid(address))
        assertNotNull(EmailAddress.errorFor(address))
    }

    @Test
    fun `blank input asks for an address rather than complaining about its shape`() {
        assertEquals(R.string.error_enter_email, EmailAddress.errorFor(""))
    }

    @Test
    fun `a disposable address is reported differently from a malformed one`() {
        assertEquals(R.string.error_email_disposable, EmailAddress.errorFor("a@yopmail.com"))
        assertEquals(R.string.error_email_invalid, EmailAddress.errorFor("notanemail"))
    }

    @Test
    fun `addresses are stored lower case and trimmed`() {
        assertEquals(
            "abhijithjaideep176@gmail.com",
            EmailAddress.normalise("  Abhijithjaideep176@Gmail.COM  ")
        )
    }

    @Test
    fun `the same inbox typed two ways normalises to one address`() {
        // Otherwise one person appears as two spellings across a booking, a receipt
        // and a profile, and a later lookup by address quietly misses.
        assertEquals(
            EmailAddress.normalise("Someone@Example.com"),
            EmailAddress.normalise("someone@example.com")
        )
    }

    @Test
    fun `normalising leaves an already clean address alone`() {
        val clean = "someone@kalakshetra.org"

        assertEquals(clean, EmailAddress.normalise(clean))
    }

    @Test
    fun `a valid address has no error`() {
        assertNull(EmailAddress.errorFor("abhijithjaideep176@gmail.com"))
    }
}
