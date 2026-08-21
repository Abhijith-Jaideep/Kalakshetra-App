package com.example.kalakshetra.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * [navLabel] is the short bottom-bar caption; [title] is the full heading shown on the
 * screen itself. Five tabs share the bar, so full names like "Events Registration" only
 * fit as headings.
 */
sealed class Screen(
    val route: String,
    val navLabel: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : Screen("home", "Home", "Home", Icons.Default.Home)

    object Events : Screen("events", "Events", "Events Registration", Icons.Default.Event)

    object Gallery : Screen("gallery", "Gallery", "Gallery", Icons.Default.PhotoLibrary)

    object Booking : Screen("booking", "Studio", "Studio Booking", Icons.Default.Mic)

    object Contact : Screen("contact", "Contact", "Contact Us", Icons.Default.ContactPhone)

    object Profile : Screen("profile", "Profile", "Profile", Icons.Default.Person)
}
