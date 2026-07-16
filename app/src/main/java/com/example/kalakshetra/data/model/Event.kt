package com.example.kalakshetra.data.model

data class Event(
    val id: Int,
    val title: String,
    val description: String,
    val day: String,
    val time: String,
    val location: String,
    val category: String,
    val isLive: Boolean,
    val registrationCount: Int,
    val registrationLimit: Int,
    val imageRes: Int? = null
)