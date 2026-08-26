package com.example.kalakshetra.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Facebook
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.kalakshetra.R

/**
 * Follow buttons for the channels the business actually posts on.
 *
 * Shown on Home and on Contact, because those are the two places someone lands when
 * they are deciding whether this is a real organisation worth following.
 *
 * Either button hides itself when its link is not configured, the same way the home
 * screen hides the live player without a channel id. That means the Facebook button
 * simply does not appear until facebook_page_url is filled in, rather than shipping a
 * button that goes nowhere.
 */
@Composable
fun SocialLinks(modifier: Modifier = Modifier) {
    val channelId = stringResource(R.string.youtube_channel_id)
    val facebookUrl = stringResource(R.string.facebook_page_url)

    if (channelId.isBlank() && facebookUrl.isBlank()) {
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.follow_us),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium
        )

        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (channelId.isNotBlank()) {
                SocialButton(
                    icon = Icons.Default.SmartDisplay,
                    label = stringResource(R.string.youtube),
                    // The channel page rather than the live tab: this is a follow
                    // button, not a "watch now" one.
                    url = "https://www.youtube.com/channel/$channelId"
                )
            }

            if (facebookUrl.isNotBlank()) {
                SocialButton(
                    icon = Icons.Default.Facebook,
                    label = stringResource(R.string.facebook),
                    url = facebookUrl
                )
            }
        }
    }
}

@Composable
private fun SocialButton(
    icon: ImageVector,
    label: String,
    url: String
) {
    val context = LocalContext.current
    val noApp = stringResource(R.string.could_not_open_link)
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = shape
            )
            .clickable {
                // Opens the app if it is installed, the browser otherwise. Android
                // picks; nothing here needs to know which.
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (exception: ActivityNotFoundException) {
                    Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
                }
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            // The label beside it already says which this is, so repeating it here
            // would have a screen reader announce the name twice.
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )

        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
