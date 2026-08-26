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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.kalakshetra.BuildConfig
import com.example.kalakshetra.R

/**
 * Links to the policy pages, opened in a browser.
 *
 * Razorpay requires the five documents to be reachable, and a customer deciding
 * whether to pay should be able to find the refund terms without leaving the app to
 * hunt for them. The pages themselves live in the Apps Script deployment
 * (apps-script/Pages.gs), so the wording is changed in one place and every copy of
 * the app follows without a release.
 *
 * They are links rather than screens on purpose. Built into the app, the same text
 * would need translating, re-laying out, and shipping again every time a policy is
 * reworded -- and a policy that is expensive to correct is a policy that stays wrong.
 */
@Composable
fun PolicyLinks(modifier: Modifier = Modifier) {
    // The same deployment that takes payments serves the pages, so there is no second
    // URL to configure. Blank in a build without local.properties, and rather than
    // showing five rows that all fail, the whole section hides -- the same way
    // SocialLinks hides a button whose link is not set.
    val endpoint = BuildConfig.PAYMENTS_ENDPOINT

    if (endpoint.isBlank()) {
        return
    }

    val shape = RoundedCornerShape(16.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.policies),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = shape
                )
        ) {
            // Ordered as a reader needs them, not as Razorpay lists them: what the
            // place is, then what it costs you to change your mind, then the legal
            // pair. Refunds are the one people actually go looking for.
            val pages = listOf(
                "about" to R.string.policy_about,
                "refunds" to R.string.policy_refunds,
                "terms" to R.string.policy_terms,
                "privacy" to R.string.policy_privacy,
                "delete" to R.string.policy_delete
            )

            pages.forEachIndexed { index, (page, labelRes) ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }

                PolicyRow(
                    label = stringResource(labelRes),
                    url = "$endpoint?page=$page"
                )
            }
        }
    }
}

@Composable
private fun PolicyRow(label: String, url: String) {
    val context = LocalContext.current
    val noApp = stringResource(R.string.could_not_open_link)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // A phone with no browser at all is unlikely but not impossible, and
                // an uncaught ActivityNotFoundException takes the whole app down.
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (exception: ActivityNotFoundException) {
                    Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
                }
            }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )

        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            // The row's own label names the destination; announcing "opens in
            // browser" on every one of the five would be five repetitions of the
            // same thing. The label is the useful half.
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
