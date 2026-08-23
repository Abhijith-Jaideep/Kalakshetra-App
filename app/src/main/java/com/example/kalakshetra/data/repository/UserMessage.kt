package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.ErrorMessages
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException

/**
 * The message to show a person for a failure.
 *
 * One bridge for every repository, so an error means the same thing wherever it
 * surfaces, and so no SDK wording can reach a screen by being passed through as
 * `exception.message`.
 *
 * Nothing here logs. Callers that want the original for debugging should log it
 * themselves; the point of this is that the original never becomes the message.
 */
fun Throwable.userMessage(): String = when (this) {
    is FirebaseAuthException -> ErrorMessages.forAuthCode(errorCode)

    is FirebaseFirestoreException -> ErrorMessages.forFirestoreCode(code.name)

    is IOException -> ErrorMessages.forNetwork(this)

    // Repositories raise their own exceptions with wording already written for a
    // person -- "This booking is not awaiting payment" -- and those are worth keeping.
    // Anything that still reads like an SDK message is replaced.
    else -> ErrorMessages.readable(message)
}
