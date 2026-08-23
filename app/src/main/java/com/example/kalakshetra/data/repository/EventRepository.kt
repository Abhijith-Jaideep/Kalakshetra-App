package com.example.kalakshetra.data.repository

import android.util.Log
import com.example.kalakshetra.data.model.Event
import com.google.firebase.firestore.FirebaseFirestore

class EventRepository {

    private val firestore = FirebaseFirestore.getInstance()

    /**
     * Loads events from Firestore, ordered by their sortOrder field.
     *
     * Firestore is the only source. There was once a hardcoded fallback so the app
     * stayed usable before the collection was populated, and it had to go: the
     * security rules check a registration's price against events/{eventId}, so an
     * event that existed only inside the app looked bookable and then failed with
     * "insufficient permissions" the moment someone tapped Confirm. An empty list is
     * the honest answer, and the screen says so.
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

                if (events.isEmpty() && snapshot.size() > 0) {
                    // Documents exist but none survived deserialisation, which means
                    // the data is malformed rather than absent. Worth distinguishing:
                    // one says "seed the collection", the other says "check the field
                    // types in the console".
                    Log.w(
                        TAG,
                        "Read ${snapshot.size()} event documents but none were usable. " +
                            "Check price and slot limits are numbers, not strings."
                    )
                }

                onSuccess(events)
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
