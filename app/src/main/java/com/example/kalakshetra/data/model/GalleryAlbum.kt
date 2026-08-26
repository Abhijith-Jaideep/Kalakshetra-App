package com.example.kalakshetra.data.model

import com.google.firebase.firestore.DocumentId

/**
 * A photo album, backed by a Google Drive folder.
 *
 * Adding an album is two steps for the owner: create a Drive subfolder and add one row
 * here with its id. Adding photos is just dropping files into that folder.
 *
 * The Drive folder must be shared "Anyone with the link" for the app to read it.
 */
data class GalleryAlbum(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val description: String = "",
    /**
     * Malayalam versions of the two fields above, for the language switch. Album names
     * are typed by the owner, so they cannot be string resources. Empty means "not
     * translated yet" and falls back to the English rather than showing a blank card.
     */
    val titleMl: String = "",
    val descriptionMl: String = "",
    /** The part of the Drive folder URL after /folders/. */
    val driveFolderId: String = "",
    /** Lower values appear first. */
    val sortOrder: Int = 0
)

/** One image inside an album. */
data class GalleryImage(
    val fileId: String,
    val name: String
) {
    /** Grid-sized version, to avoid pulling full resolution into a thumbnail. */
    val thumbnailUrl: String
        get() = "https://lh3.googleusercontent.com/d/$fileId=w600"

    /** Larger version used by the full-screen viewer. */
    val fullUrl: String
        get() = "https://lh3.googleusercontent.com/d/$fileId=w1600"
}
