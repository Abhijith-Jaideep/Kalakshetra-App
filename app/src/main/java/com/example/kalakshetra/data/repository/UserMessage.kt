package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.AppStrings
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
    is FirebaseAuthException -> AppStrings.get(ErrorMessages.forAuthCode(errorCode))

    is FirebaseFirestoreException ->
        AppStrings.get(ErrorMessages.forFirestoreCode(code.name))

    is IOException -> AppStrings.get(ErrorMessages.forNetwork(this))

    // Repositories and the backend raise their own exceptions with wording already
    // written for a person -- "That code is not right. 3 attempts left." -- and those
    // are worth keeping. Anything that still reads like an SDK message is replaced.
    else -> if (ErrorMessages.isTechnical(message)) {
        AppStrings.get(ErrorMessages.GENERIC)
    } else {
        message!!
    }
}
