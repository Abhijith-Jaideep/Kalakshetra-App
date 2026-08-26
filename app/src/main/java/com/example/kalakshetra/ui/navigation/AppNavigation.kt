package com.example.kalakshetra.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.kalakshetra.ui.components.KalakshetraTopBar
import com.example.kalakshetra.ui.screens.ContactScreen
import com.example.kalakshetra.ui.screens.EventsScreen
import com.example.kalakshetra.ui.screens.GalleryScreen
import com.example.kalakshetra.ui.screens.HomePage
import com.example.kalakshetra.ui.screens.ProfileScreen
import com.example.kalakshetra.ui.screens.StudioBookingScreen

@Composable
fun AppNavigation(
    onLogout: () -> Unit,
    isDarkTheme: Boolean = false,
    onToggleTheme: (() -> Unit)? = null,
    isMalayalam: Boolean = false,
    onToggleLanguage: (() -> Unit)? = null
) {
    val navController = rememberNavController()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,

        topBar = {
            KalakshetraTopBar(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                isMalayalam = isMalayalam,
                onToggleLanguage = onToggleLanguage,
                onProfileClick = {
                    navController.navigate(Screen.Profile.route) {
                        launchSingleTop = true
                    }
                }
            )
        },

        bottomBar = {
            BottomNavigationBar(navController = navController)
        }
    ) { innerPadding ->

        // Screens slide in the direction the tab sits in the bar: moving right along
        // the bar slides content in from the right, and back again coming the other
        // way. A single fixed direction would feel wrong half the time.
        val tabOrder = listOf(
            Screen.Home.route,
            Screen.Events.route,
            Screen.Gallery.route,
            Screen.Booking.route,
            Screen.Contact.route
        )

        fun AnimatedContentTransitionScope<NavBackStackEntry>.slideDirection():
            AnimatedContentTransitionScope.SlideDirection {
            val from = tabOrder.indexOf(initialState.destination.route)
            val to = tabOrder.indexOf(targetState.destination.route)

            // Profile is not in the bar; treat it as arriving from the right.
            return if (from == -1 || to == -1 || to > from) {
                AnimatedContentTransitionScope.SlideDirection.Left
            } else {
                AnimatedContentTransitionScope.SlideDirection.Right
            }
        }

        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            // This is what reserves room for the top bar and the bottom nav, so no
            // screen should pad for them again. Several used to add 120dp of their own
            // and ended up stopping well short of the bar.
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                slideIntoContainer(slideDirection(), animationSpec = tween(SLIDE_MILLIS))
            },
            exitTransition = {
                slideOutOfContainer(slideDirection(), animationSpec = tween(SLIDE_MILLIS))
            },
            popEnterTransition = {
                slideIntoContainer(slideDirection(), animationSpec = tween(SLIDE_MILLIS))
            },
            popExitTransition = {
                slideOutOfContainer(slideDirection(), animationSpec = tween(SLIDE_MILLIS))
            }
        ) {
            composable(Screen.Home.route) {
                // The badges are shortcuts into the tabs they describe, so they move
                // between tabs exactly as the bottom bar does rather than stacking a
                // second copy of a tab on top of Home.
                fun openTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                HomePage(
                    onEventsClick = { openTab(Screen.Events.route) },
                    onGalleryClick = { openTab(Screen.Gallery.route) },
                    onCommunityClick = { openTab(Screen.Contact.route) },
                    onStudioClick = { openTab(Screen.Booking.route) }
                )
            }

            composable(Screen.Events.route) {
                EventsScreen()
            }

            composable(Screen.Gallery.route) {
                GalleryScreen()
            }

            composable(Screen.Booking.route) {
                StudioBookingScreen()
            }

            composable(Screen.Contact.route) {
                ContactScreen()
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onLogout = onLogout
                )
            }
        }
    }
}

/** Long enough to read as movement, short enough not to delay a tab tap. */
private const val SLIDE_MILLIS = 280
