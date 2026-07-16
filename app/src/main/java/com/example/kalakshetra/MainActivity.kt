package com.example.kalakshetra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.ui.navigation.AppNavigation
import com.example.kalakshetra.ui.screens.AuthScreen
import com.example.kalakshetra.ui.theme.KalakshetraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            KalakshetraTheme {
                val authRepository = remember { AuthRepository() }

                var isLoggedIn by remember {
                    mutableStateOf(authRepository.isUserLoggedIn())
                }
                if(isLoggedIn)
                    AppNavigation(
                        onLogout = {
                            authRepository.logout()
                            isLoggedIn = false
                        }
                    )
                else
                    AuthScreen(
                        onAuthSuccess = {
                            isLoggedIn = true
                        }
                    )
            }
        }
    }
}
