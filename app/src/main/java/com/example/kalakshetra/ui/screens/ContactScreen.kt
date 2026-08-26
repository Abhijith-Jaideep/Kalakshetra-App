package com.example.kalakshetra.ui.screens


import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PunchClock
import androidx.compose.material.icons.filled.Whatsapp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.kalakshetra.R
import com.example.kalakshetra.ui.components.PolicyLinks
import com.example.kalakshetra.ui.components.SocialLinks
import com.example.kalakshetra.ui.theme.KalakshetraTheme
import androidx.compose.foundation.layout.fillMaxSize

@Composable
fun ContactScreen()
{
    Column(
        modifier = Modifier
            // fillMaxSize and a background were both missing: the column was only as
            // tall as its content, so the screen ended wherever the text did.
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            // 24dp at the bottom like the other screens; 8dp left the last card
            // sitting almost against the nav bar at the end of the scroll.
            .padding(top = 24.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.contact_us),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 34.sp,
        )
        Text(
            text = stringResource(R.string.get_in_touch_with_us),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.padding(bottom = 16.dp))
        PhoneCard()
        Spacer(modifier = Modifier.padding(bottom = 16.dp))
        EmailCard()
        Spacer(modifier = Modifier.padding(bottom = 16.dp))
        AddressCard()
        Spacer(modifier = Modifier.padding(bottom = 16.dp))
        WorkingHoursCard()
        Spacer(modifier = Modifier.padding(bottom = 16.dp))
        WhatsappGroupCard()
        Spacer(modifier = Modifier.padding(bottom = 20.dp))
        SocialLinks()
        // Last on the screen deliberately. Someone opens Contact to reach a person;
        // the policies are what they scroll to when they want the refund terms, and
        // putting them above the phone number would push the useful part down.
        Spacer(modifier = Modifier.padding(bottom = 24.dp))
        PolicyLinks()

    }
}

@Composable
fun PhoneCard(){

    val context = LocalContext.current
    val phoneNumber = stringResource(R.string.phone_number)
    Column(
        modifier = Modifier.contactCard()
            .clickable {
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = "tel:$phoneNumber".toUri()
                }
                context.startActivity(intent)
            }
    ) {
        Row(
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = stringResource(R.string.Phone),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(8.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.Phone),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                )

                Text(
                    text = stringResource(R.string.phone_number),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )

                Text(
                    text = stringResource(R.string.tap_to_call),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}

@Composable
fun EmailCard(){
    val context = LocalContext.current
    val email = stringResource(R.string.mailid)
    Column(
        modifier = Modifier.contactCard()
            .clickable{
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = "mailto:$email".toUri()
                }
                context.startActivity(intent)
            }
    ) {
        Row(
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Mail,
                contentDescription = stringResource(R.string.Email),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(8.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.Email),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                )

                Text(
                    text = stringResource(R.string.mailid),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )

                Text(
                    text = stringResource(R.string.tap_to_email),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}

@Composable
fun AddressCard(){
    val context = LocalContext.current
    val address = stringResource(R.string.address_line)
    val noMapsApp = stringResource(R.string.no_maps_app)

    Column(
        modifier = Modifier.contactCard()
            .clickable {
                // geo: with a q= label opens the maps app on the place rather than at
                // bare coordinates, so the pin carries a name and directions work from
                // wherever the person happens to be.
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    ("geo:0,0?q=" + Uri.encode(address)).toUri()
                )

                try {
                    context.startActivity(intent)
                } catch (exception: ActivityNotFoundException) {
                    // A phone with no maps app at all is rare but not impossible, and
                    // an unhandled intent would take the whole app down.
                    Toast.makeText(context, noMapsApp, Toast.LENGTH_SHORT).show()
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = stringResource(R.string.address),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(8.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.address),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                )

                Text(
                    text = stringResource(R.string.tap_for_directions),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 13.sp
                )

                Text(
                    text = stringResource(R.string.address_line),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

            }
        }
    }
}

@Composable
fun WorkingHoursCard(){
    Column(
        modifier = Modifier.contactCard()
    ) {
        Row(
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = stringResource(R.string.working_hours),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(8.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.working_hours),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                )

                Text(
                    text = stringResource(R.string.business_hours),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )

            }
        }
    }
}

@Composable
fun WhatsappGroupCard(){
    val context = LocalContext.current
    val groupLink = stringResource(R.string.whatsapp_group_link)

    Column(
        modifier = Modifier
            .contactCard()
            .clickable {
                // Opens WhatsApp if installed, otherwise the invite page in a browser.
                // Wrapped because a device with neither would otherwise crash the app.
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(groupLink))
                    )
                } catch (exception: ActivityNotFoundException) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.could_not_open_whatsapp),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ){
        Row(
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Whatsapp,
                contentDescription = stringResource(R.string.working_hours),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(8.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.chat_with_us),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                )

                Text(
                    text = stringResource(R.string.chat_with_us_desc),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

/**
 * The rounded, outlined surface every other screen's cards already use.
 *
 * These five were plain rectangles sitting edge to edge, which read as a different app
 * from the one on either side of them.
 */
@Composable
private fun Modifier.contactCard(): Modifier {
    val shape = RoundedCornerShape(16.dp)
    return this
        .fillMaxWidth()
        // Clip before the click, so the ripple stops at the rounded corner.
        .clip(shape)
        .background(color = MaterialTheme.colorScheme.surface)
        .border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline,
            shape = shape
        )
}

@Preview(showBackground=true,
    showSystemUi = true)
@Composable
fun ContactScreenPreview(){
    KalakshetraTheme {
        ContactScreen()
    }
}
