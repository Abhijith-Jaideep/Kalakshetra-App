package com.example.kalakshetra.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.repository.BookingRepository
import com.example.kalakshetra.data.repository.EventRepository
import com.example.kalakshetra.ui.components.LaunchNoticeCard
import com.example.kalakshetra.ui.components.LiveStreamCard
import com.example.kalakshetra.ui.theme.KalakshetraTheme

@Composable
fun HomePage(modifier: Modifier = Modifier){
    val eventRepository = remember { EventRepository() }
    val bookingRepository = remember { BookingRepository() }

    // The card always shows. If the user has registered it shows their booking; if not
    // it points them at whichever event is coming up soonest.
    var events by remember { mutableStateOf<List<Event>>(emptyList()) }
    var registeredBooking by remember { mutableStateOf<Booking?>(null) }

    LaunchedEffect(Unit) {
        // The home page still reads fine without these, so failures leave the card in
        // its empty state rather than blocking the whole screen.
        eventRepository.getEvents(
            onSuccess = { events = it },
            onError = { }
        )

        bookingRepository.getUserBookings(
            onSuccess = { bookings ->
                registeredBooking = bookings.firstOrNull {
                    it.bookingType == BookingType.EVENT_PARTICIPATION
                }
            },
            onError = { }
        )
    }

    val registeredEvent = remember(events, registeredBooking) {
        registeredBooking?.let { booking ->
            events.firstOrNull { it.id == booking.eventId }
        }
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp, bottom = 128.dp)
    ) {
        Brander()
        Spacer(Modifier.height(20.dp))
        Badges(eventCount = events.size)
        Spacer(Modifier.height(20.dp))
        NextEventCard(
            registeredEvent = registeredEvent,
            registeredBooking = registeredBooking
        )
        Spacer(Modifier.height(20.dp))

        // Hidden entirely until a channel id is configured.
        val channelId = stringResource(R.string.youtube_channel_id)

        if (channelId.isNotBlank()) {
            // The card checks whether the channel is broadcasting and shows the
            // in-app player only when it is; otherwise its own "not live" card.
            LiveStreamCard(
                channelId = channelId,
                title = stringResource(R.string.live_stream)
            )
            Spacer(Modifier.height(20.dp))
        }
        AboutUsCard()
        Spacer(Modifier.height(20.dp))
        FeatureGrid()
        Spacer(Modifier.height(20.dp))
        OurMission()
        Spacer(Modifier.height(20.dp))
        LaunchNoticeCard()
    }
}

@Composable
fun Brander(modifier: Modifier = Modifier){
    val logoImage = painterResource(R.drawable.logo)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 30.dp)
        ,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFD700).copy(alpha = 0.65f),
                                    Color(0xFFD4AF37).copy(alpha = 0.30f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.maxDimension / 2f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .border(
                            width = 3.dp,
                            color = Color(0xFFFFD700),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = logoImage,
                        contentDescription = stringResource(R.string.logo_content_description),
                        modifier = Modifier.size(150.dp)
                    )
                }
            }
        }
        // Two separate Texts rather than one annotated string: "The Kalakshetra" wraps
        // onto two lines, and a single Text cannot give the title and the subtitle
        // different line heights, so the wrapped title lines collided.
        Text(
            text = stringResource(R.string.app_title),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 42.sp,
            lineHeight = 50.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.events_hub),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Badges(
    eventCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        BadgeCard(
            // A headline figure, not a live count. The app deliberately does not
            // count user accounts: the security rules stop anyone reading other
            // people's documents, and that is worth more than an accurate badge.
            number = "200+",
            label = stringResource(R.string.subscribers),
            modifier = Modifier.weight(1f)
        )

        BadgeCard(
            number = if (eventCount > 0) "$eventCount" else "-",
            label = stringResource(R.string.events),
            modifier = Modifier.weight(1f)
        )

        BadgeCard(
            number = "1+",
            label = stringResource(R.string.years),
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Always present on the home page: either the event this user registered for, or a
 * note that they have not registered. Deliberately says nothing about other events.
 */
@Composable
fun NextEventCard(
    registeredEvent: Event?,
    registeredBooking: Booking?,
    modifier: Modifier = Modifier
) {
    if (registeredEvent != null) {
        MyNextEvent(
            event = registeredEvent,
            booking = registeredBooking,
            modifier = modifier
        )
        return
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(brush = homeCardGradient())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.next_registered_event),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "You have not registered for any event yet.",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp
            )
        }
    }
}

/**
 * The event this user is registered for, with the slot they booked.
 */
@Composable
private fun MyNextEvent(
    event: Event,
    booking: Booking?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(brush = homeCardGradient())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.next_registered_event),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = event.title,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (event.live) {
                    Text(
                        text = stringResource(R.string.status_live),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "${event.day}, ${event.time}",
                color = MaterialTheme.colorScheme.primary
            )

            booking?.selectedTimeSlot?.takeIf { it.isNotEmpty() }?.let { slot ->
                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Your slot: $slot",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp
                )
            }

            booking?.status?.takeIf { it.isNotEmpty() }?.let { status ->
                Text(
                    text = "Status: ${BookingStatus.labelOf(status)}",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun AboutUsCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = homeCardGradient()
                )
                .border(
                    2.dp,
                    MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(10.dp)
                )
                .padding(16.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        append(stringResource(R.string.about_us_title)+"\n")
                    }

                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        append(stringResource(R.string.about_us_description))
                    }
                }
            )
        }
    }
}

@Composable
fun FeatureGrid(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                title = "Music Classes",
                subtitle = "Professional training",
                icon = Icons.Default.MusicNote,
                modifier = Modifier.weight(1f)
            )

            FeatureCard(
                title = "Weekly Events",
                subtitle = "Live performances",
                icon = Icons.Default.CalendarMonth,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                title = "Community",
                subtitle = "Join our family",
                icon = Icons.Default.Groups,
                modifier = Modifier.weight(1f)
            )

            FeatureCard(
                title = "Growth",
                subtitle = "Develop your talent",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun FeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(145.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = homeCardGradient()
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun OurMission(){
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 3.dp,color = Color.DarkGray, shape = RoundedCornerShape(10.dp))
            ,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
    ){
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = homeCardGradient()
                )
                .padding(16.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        append(stringResource(R.string.our_mission_title)+"\n")
                    }

                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.primary,
                            fontStyle = FontStyle.Italic
                        )
                    ) {
                        append(stringResource(R.string.our_mission_description))
                    }
                }
            )
        }
    }
}

@Composable
fun BadgeCard(
    number: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = number,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
@Composable
fun homeCardGradient(): Brush {
    // Derived from the active colour scheme, NOT isSystemInDarkTheme(). The latter
    // reads the phone's setting and so ignored the in-app light/dark toggle, leaving
    // these cards on the wrong palette whenever the two disagreed.
    val colors = MaterialTheme.colorScheme

    return Brush.verticalGradient(
        colors = listOf(colors.surface, colors.background)
    )
}

@Preview(showBackground=true,
    showSystemUi = true)
@Composable
fun HomePagePreview()
{
    KalakshetraTheme {
        HomePage()
    }
}
