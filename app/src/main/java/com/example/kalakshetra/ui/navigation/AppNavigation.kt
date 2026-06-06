package com.example.kalakshetra.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.kalakshetra.ui.screens.HomePage
import com.example.kalakshetra.ui.screens.BookingScreen
import com.example.kalakshetra.ui.screens.ContactScreen
import com.example.kalakshetra.ui.screens.EventsScreen
import com.example.kalakshetra.ui.screens.GalleryScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomNavigationBar(navController = navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomePage()
            }

            composable(Screen.Events.route) {
                EventsScreen()
            }

            composable(Screen.Gallery.route) {
                GalleryScreen()
            }

            composable(Screen.Booking.route) {
                BookingScreen()
            }

            composable(Screen.Contact.route) {
                ContactScreen()
            }
        }
    }
}