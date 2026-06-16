package com.example.kalakshetra.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ContactCard(){
    Column() {
        Text(
            text = "Contact Card"
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = false
)
@Composable
fun ContactCardPreview() {
    ContactCard()
}