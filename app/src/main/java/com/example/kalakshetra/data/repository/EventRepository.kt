package com.example.kalakshetra.data.repository

import android.util.Log
import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.source.EventDataSource
import com.google.firebase.firestore.FirebaseFirestore

class EventRepository {

    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Loads events from Firestore, ordered by their sortOrder field.
     *
     * Until the "events" collection is populated this falls back to
     * [EventDataSource] so the app stays usable. Remove the fallback once real
     * event data is in Firestore.
     */
    fun getEvents(
        onSuccess: (List<Event>) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_EVENTS)
            .orderBy("sortOrder")
            .get()
            .addOnSuccessListener { snapshot ->
                // Deserialized one document at a time on purpose. toObjects() throws on
                // the first bad document and takes the whole screen down with it; a
                // single mistyped field in the console should never crash the app.
                val events = snapshot.documents.mapNotNull { document ->
                    try {
                        document.toObject(Event::class.java)
                    } catch (exception: Exception) {
                        Log.w(
                            TAG,
                            "Skipping malformed event '${document.id}': ${exception.message}"
                        )
                        null
                    }
                }

                if (events.isEmpty()) {
                    // Worth shouting about: the fallback keeps the app looking healthy
                    // while every registration is denied. The security rules read
                    // events/{eventId} to check the price and seat limit, so booking an
                    // event that only exists locally fails with "Missing or insufficient
                    // permissions" at the moment the user taps Confirm.
                    Log.w(
                        TAG,
                        "Firestore returned no usable events (${snapshot.size()} " +
                            "documents read). Falling back to EventDataSource: " +
                            "REGISTRATIONS WILL BE DENIED. Seed the events collection, " +
                            "and check baseAmount and slot limits are numbers."
                    )
                }

                onSuccess(events.ifEmpty { EventDataSource.events })
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load events")
            }
    }

    fun getEventById(
        eventId: String,
        onSuccess: (Event?) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_EVENTS)
            .document(eventId)
            .get()
            .addOnSuccessListener { document ->
                onSuccess(document.toObject(Event::class.java))
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load event")
            }
    }

    companion object {
        private const val TAG = "EventRepository"
        private const val COLLECTION_EVENTS = "events"
    }
}
