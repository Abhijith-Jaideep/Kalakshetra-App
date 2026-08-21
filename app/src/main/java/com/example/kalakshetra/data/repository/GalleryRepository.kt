package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.GalleryAlbum
import com.google.firebase.firestore.FirebaseFirestore

class GalleryRepository {

    private val firestore = FirebaseFirestore.getInstance()

    /** Albums are managed from the Firebase console; the app only reads them. */
    fun getAlbums(
        onSuccess: (List<GalleryAlbum>) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection(COLLECTION_ALBUMS)
            .orderBy("sortOrder")
            .get()
            .addOnSuccessListener { snapshot ->
                onSuccess(snapshot.toObjects(GalleryAlbum::class.java))
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Failed to load albums")
            }
    }

    companion object {
        private const val COLLECTION_ALBUMS = "galleryAlbums"
    }
}
