package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AuthRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun signup(
        fullName: String,
        phoneNumber: String,
        email: String,
        password: String,
        gender: String,
        /** Receives the new user's id, which the caller needs to send a code to. */
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid

                if (uid == null) {
                    onError("User ID not found")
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
     * Emails a password reset link.
     *
     * Firebase reports success whether or not an account exists, and this passes that
     * through unchanged. Saying "no account with that email" would turn the login
     * screen into a way of asking which of your customers have accounts.
     */
    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.sendPasswordResetEmail(email.trim())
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
            onError("You must be logged in")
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