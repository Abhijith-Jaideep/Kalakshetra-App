package com.example.kalakshetra.data.model

data class GalleryFolder(
    val title: String,
    val itemCount: Int,
    val type: GalleryType
)

enum class GalleryType {
    PHOTO,
    VIDEO
}