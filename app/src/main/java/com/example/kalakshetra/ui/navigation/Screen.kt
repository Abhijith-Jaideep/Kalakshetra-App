package com.example.kalakshetra.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.kalakshetra.R

/**
 * [navLabel] is the short bottom-bar caption; [title] is the full heading shown on the
 * screen itself. Five tabs share the bar, so full names like "Events Registration" only
 * fit as headings.
 *
 * Both are string resources rather than text. These labels are the most visible words
 * in the app -- they are on screen the whole time -- and holding them as Strings here
 * would have left the bottom bar in English no matter what language the app was set to.
 */
sealed class Screen(
    val route: String,
    @StringRes val navLabel: Int,
    @StringRes val title: Int,
    val icon: ImageVector
) {
    object Home : Screen("home", R.string.nav_home, R.string.home, Icons.Default.Home)

    object Events : Screen(
        "events",
        R.string.nav_events,
        R.string.events_registration,
        Icons.Default.Event
    )

    object Gallery : Screen(
        "gallery",
        R.string.nav_gallery,
        R.string.gallery,
        Icons.Default.PhotoLibrary
    )

    object Booking : Screen(
        "booking",
        R.string.nav_studio,
        R.string.studio_booking,
        Icons.Default.Mic
    )

    object Contact : Screen(
        "contact",
        R.string.nav_contact,
        R.string.contact_us,
        Icons.Default.ContactPhone
    )

    object Profile : Screen(
        "profile",
        R.string.nav_profile,
        R.string.profile,
        Icons.Default.Person
    )
}
