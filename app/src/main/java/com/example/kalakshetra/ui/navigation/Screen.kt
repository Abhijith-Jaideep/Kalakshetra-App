package com.example.kalakshetra.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Events : Screen("events", "Events", Icons.Default.Event)
    object Gallery : Screen("gallery", "Gallery", Icons.Default.PhotoLibrary)
    object Booking : Screen("booking", "Booking", Icons.Default.BookOnline)
    object Contact : Screen("contact", "Contact", Icons.Default.ContactPhone)
    object Profile : Screen(route = "profile", title = "Profile", icon = Icons.Default.Person)
}