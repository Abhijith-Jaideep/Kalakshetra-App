package com.example.kalakshetra.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A spinner with a line of text, for anything the app is waiting on.
 *
 * Text alone left a screen looking stalled rather than busy, which is the difference
 * between "loading" and "broken" to someone waiting.
 */
@Composable
fun LoadingRow(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp
        )

        Spacer(modifier = Modifier.padding(horizontal = 6.dp))

        Text(
            text = text,
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

/**
 * Button label that turns into a spinner while work is in flight.
 *
 * Sized to match the text it replaces so the button does not jump, and drawn in the
 * button's own content colour so it reads as part of the button rather than on top.
 */
@Composable
fun ButtonLabel(
    text: String,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )

            Spacer(modifier = Modifier.padding(horizontal = 5.dp))
        }

        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        )
    }
}
