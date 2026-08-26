package com.example.kalakshetra.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.R

/**
 * Tells people the app is new and invites them to report problems.
 *
 * Placed at the foot of the home page rather than as a popup: a launch notice should be
 * findable, not something to dismiss before every use. Tapping it opens an email to
 * Kalakshetra with the subject filled in, so a report takes one tap rather than someone
 * hunting for an address.
 */
@Composable
fun LaunchNoticeCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val address = stringResource(R.string.mailid)
    val subject = stringResource(R.string.beta_email_subject)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$address")
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                }

                // A device with no mail app would otherwise crash the app.
                try {
                    context.startActivity(intent)
                } catch (exception: ActivityNotFoundException) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.no_email_app, address),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.padding(horizontal = 4.dp))

            Text(
                text = stringResource(R.string.beta_title),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = stringResource(R.string.beta_message),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )

        Text(
            text = stringResource(R.string.beta_action),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
