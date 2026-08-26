package com.example.kalakshetra.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R

@Composable
fun ContactCard(){
    Column() {
        Text(
            text = stringResource(R.string.contact_card)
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