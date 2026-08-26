package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.User
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings

class AuthRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun signup(
        fullName: String,
        phoneNumber: String,
        email: String,
        password: String,
        gender: String,
        /** Receives the new user's id. */
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid

                if (uid == null) {
                    onError(AppStrings.get(R.string.error_save_profile_failed))
                    return@addOnSuccessListener
                }

                val user = User(
                    uid = uid,
                    fullName = fullName,
                    phoneNumber = phoneNumber,
                    email = email,
                    // Needed for the ladies-only batch and for events with a
                    // gender-split capacity, such as Ganamela.
                    gender = gender
                )

                firestore.collection("users")
                    .document(uid)
                    .set(user)
                    .addOnSuccessListener {
                        onSuccess(uid)
                    }
                    .addOnFailureListener { exception ->
                        // The Auth account already exists by this point. Remove it so
                        // the email is not left claimed by an account with no profile,
                        // which would make signing up again fail with
                        // "email already in use".
                        result.user?.delete()
                        onError(exception.userMessage())
                    }
            }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    /**
     * Mails a password reset link, sent by Firebase itself.
     *
     * Sending this from our own backend instead was tried and abandoned: generating a
     * link needs an admin scope, and an admin scope drags in a Cloud project link and
     * an OAuth consent screen whose tokens expire every seven days. Deliverability is
     * worth fixing in Firebase's SMTP settings rather than by moving the send.
     *
     * An address with no account is reported as success. The screen promises "if that
     * email has an account, a reset link is on its way", and that is only true if an
     * address without one looks identical -- otherwise this screen becomes a way to
     * find out who has registered. It also avoids a plainly wrong message: the code
     * for an unknown account maps to "Email or password is incorrect", which makes no
     * sense on a screen with no password field.
     */
    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                if ((exception as? FirebaseAuthException)?.errorCode ==
                    "ERROR_USER_NOT_FOUND"
                ) {
                    onSuccess()
                } else {
                    onError(exception.userMessage())
                }
            }
    }

    fun login(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }


    /**
     * Proves the person at the phone is the account holder, by password.
     *
     * Firebase refuses to delete an account on a login that is more than a few minutes
     * old, and finding that out halfway through a deletion would be the worst possible
     * moment: the records would already be gone. Doing it first turns that failure
     * into a wrong-password message before anything has been touched.
     */
    fun reauthenticate(
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser
        val email = user?.email

        if (user == null || email.isNullOrBlank()) {
            onError(AppStrings.get(R.string.error_not_signed_in))
            return
        }

        user.reauthenticate(EmailAuthProvider.getCredential(email, password))
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onError(exception.userMessage()) }
    }

    /**
     * Removes the login itself.
     *
     * Called last, after the backend has cleared the records. The other order would
     * leave anyone whose connection dropped mid-way with no way to sign in and a
     * profile still sitting in Firestore.
     */
    fun deleteSignIn(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser

        if (user == null) {
            onSuccess()
            return
        }

        user.delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onError(exception.userMessage()) }
    }

    /** Loads the signed-in user's profile document, used to prefill booking forms. */
    fun getCurrentUser(
        onSuccess: (User?) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError(AppStrings.get(R.string.error_must_be_logged_in))
            return
        }

        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                onSuccess(document.toObject(User::class.java))
            }
            .addOnFailureListener { exception ->
                onError(exception.userMessage())
            }
    }

    fun logout() {
        auth.signOut()
    }

    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }
}