package com.example.kalakshetra.data.model

import androidx.annotation.StringRes
import com.example.kalakshetra.R

/**
 * Validation for the two contact details every booking depends on.
 *
 * Kept out of the screens because the same rules apply at signup, at registration, at
 * studio booking and on the profile, and because they are worth testing without an
 * emulator attached.
 */
object PhoneNumber {

    /**
     * Indian mobile numbers: ten digits beginning 6, 7, 8 or 9.
     *
     * Landlines and the older 2-5 prefixes are deliberately rejected. Every number
     * collected here is contacted on WhatsApp, so a number that cannot receive a
     * message is not a number worth storing.
     */
    private val MOBILE = Regex("^[6-9][0-9]{9}$")

    /**
     * Strips everything people reasonably type around a number: spaces, dashes,
     * brackets, a +91 or 91 country code, or the trunk 0.
     *
     * Returns the bare ten digits, or the cleaned input unchanged when it does not
     * look like an Indian number, so the caller can reject it rather than silently
     * mangling it into something that passes.
     */
    fun normalise(input: String): String {
        val digits = input.filter { it.isDigit() }

        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
            else -> digits
        }
    }

    fun isValid(input: String): Boolean = MOBILE.matches(normalise(input))

    /**
     * The message to show, as a string resource, or null when the number is fine.
     *
     * A resource id rather than text: this is called from screens that have to render
     * it in whichever language the app is set to, and a String decided here would be
     * fixed in English before it ever reached them.
     */
    @StringRes
    fun errorFor(input: String): Int? = when {
        input.isBlank() -> R.string.error_enter_phone

        normalise(input).length != 10 -> R.string.error_phone_length

        !isValid(input) -> R.string.error_phone_prefix

        else -> null
    }
}

object EmailAddress {

    /**
     * Deliberately loose: one @, something either side, and a dot in the domain with
     * at least two letters after it.
     *
     * Anything stricter starts rejecting addresses that genuinely work, and this is
     * not what proves an address real. Only the code we email can do that, since an
     * address that nobody can read is indistinguishable from one that does not exist.
     */
    private val FORMAT = Regex("^[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)*\\.[A-Za-z]{2,}$")

    /**
     * Domains that exist only to throw an address away after one use. Someone signing
     * up with one can still read the code, so this is not about verification: it is
     * that a booking has to stay reachable afterwards, and these do not.
     */
    private val DISPOSABLE = setOf(
        "mailinator.com",
        "guerrillamail.com",
        "10minutemail.com",
        "tempmail.com",
        "temp-mail.org",
        "throwawaymail.com",
        "yopmail.com",
        "trashmail.com",
        "sharklasers.com",
        "getnada.com"
    )

    /**
     * The form an address is stored and compared in: trimmed and lower case.
     *
     * Case never distinguishes two real inboxes in practice, and every provider this
     * app will meet treats them as one. Storing what was typed instead means the same
     * person appears as two spellings across a booking, a receipt and a profile, and
     * any later lookup by address quietly misses.
     */
    fun normalise(input: String): String = input.trim().lowercase()

    fun domainOf(input: String): String =
        input.trim().substringAfterLast('@', "").lowercase()

    fun isValid(input: String): Boolean = FORMAT.matches(input.trim())

    fun isDisposable(input: String): Boolean = domainOf(input) in DISPOSABLE

    /** The message to show, as a string resource, or null when the address is fine. */
    @StringRes
    fun errorFor(input: String): Int? = when {
        input.isBlank() -> R.string.error_enter_email

        !isValid(input) -> R.string.error_email_invalid

        isDisposable(input) -> R.string.error_email_disposable

        else -> null
    }
}
