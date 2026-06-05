package com.example.kalakshetra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.kalakshetra.ui.theme.KalakshetraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KalakshetraTheme {
                Surface(modifier = Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                ){
                    HomePage()
                }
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
        HomePage()
    }
}