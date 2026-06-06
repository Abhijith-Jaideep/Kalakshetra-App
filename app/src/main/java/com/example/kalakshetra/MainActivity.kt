package com.example.kalakshetra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.kalakshetra.ui.screens.HomePage
import com.example.kalakshetra.ui.navigation.AppNavigation
import com.example.kalakshetra.ui.navigation.BottomNavigationBar
import com.example.kalakshetra.ui.theme.KalakshetraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            KalakshetraTheme {
                AppNavigation()
            }
        }
    }
}

@Preview(showBackground = true,
    showSystemUi = true,
    name = "my preview")
@Composable
fun AppPreview() {
    KalakshetraTheme {
        AppNavigation()
    }
}