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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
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
import com.example.kalakshetra.ui.components.SocialLinks
import com.example.kalakshetra.ui.components.LiveStreamCard
import com.example.kalakshetra.ui.theme.KalakshetraTheme
import androidx.compose.runtime.mutableIntStateOf
import com.example.kalakshetra.data.repository.GalleryRepository
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import com.example.kalakshetra.ui.theme.localised
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.platform.LocalContext
import com.example.kalakshetra.data.model.EventSchedule
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.data.repository.PricingRepository
import com.example.kalakshetra.notifications.Reminders
import com.example.kalakshetra.ui.theme.AppLanguage

@Composable
fun HomePage(
    onEventsClick: () -> Unit = {},
    onGalleryClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    onStudioClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val eventRepository = remember { EventRepository() }
    val bookingRepository = remember { BookingRepository() }
    val galleryRepository = remember { GalleryRepository() }
    val authRepository = remember { AuthRepository() }
    val pricingRepository = remember { PricingRepository() }

    val context = LocalContext.current

    // Read here, in composable scope, so the reminder scheduling below can pick the
    // right language without needing to be a composable itself.
    val inMalayalam = stringResource(R.string.language_code) == AppLanguage.MALAYALAM

    // The card always shows. If the user has registered it shows their booking; if not
    // it points them at whichever event is coming up soonest.
    var events by remember { mutableStateOf<List<Event>>(emptyList()) }
    var registeredBooking by remember { mutableStateOf<Booking?>(null) }
    var albumCount by remember { mutableIntStateOf(0) }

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

        galleryRepository.getAlbums(
            onSuccess = { albumCount = it.size },
            onError = { }
        )
    }

    // Reminders are refreshed here rather than at the moment a booking is made,
    // because this is the one place that already has all three inputs: the bookings,
    // the events they belong to, and the profile carrying the karaoke due date.
    //
    // Re-running on every visit is deliberate. Each reminder is scheduled under a
    // fixed name and replaces itself, so a cancelled booking or a paid fee corrects
    // the pending reminder instead of leaving a stale one to fire.
    LaunchedEffect(events, registeredBooking) {
        if (!Reminders.canNotify(context)) {
            return@LaunchedEffect
        }

        Reminders.createChannels(context)

        bookingRepository.getUserBookings(
            onSuccess = { bookings ->
                bookings.filter { it.status == BookingStatus.CONFIRMED }
                    .forEach { booking ->
                        Reminders.forBooking(
                            context = context,
                            bookingId = booking.bookingId,
                            programName = booking.programName,
                            eventDateMillis = booking.eventDateMillis
                        )
                    }
            },
            onError = { }
        )

        // Only the streamed programme gets a "this is on today": the rest are things
        // you attend, and being told about one you have not booked is just noise.
        events.filter { it.live }.forEach { event ->
            EventSchedule.nextOccurrence(event)?.let { next ->
                Reminders.forLiveStream(
                    context = context,
                    eventId = event.id,
                    programName = localised(event.title, event.titleMl, inMalayalam),
                    nextOccurrenceMillis = next,
                    startMinuteOfDay = event.firstSlotStartMinuteOfDay
                )
            }
        }

        authRepository.getCurrentUser(
            onSuccess = { user ->
                if (user == null || !user.karaokeBatchMember) {
                    // Not a member any more: drop a reminder that would otherwise
                    // still arrive asking for a fee nobody owes.
                    Reminders.cancel(context, "karaoke-payment")
                    return@getCurrentUser
                }

                // The fee is quoted in the reminder, so it comes from the same
                // Firestore document the app and the rules price from.
                pricingRepository.getKaraokeRates(
                    onSuccess = { rates ->
                        Reminders.forKaraokePayment(
                            context = context,
                            nextPaymentDueAt = user.nextPaymentDueAt,
                            monthlyFee = rates.monthlyFee
                        )
                    },
                    onError = { }
                )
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
            // 24dp, matching every other screen. This used to be 128dp at the bottom,
            // from before the Scaffold's innerPadding reserved room for the bottom bar
            // -- so the page ended, and then there was half a screen of nothing before
            // the nav bar started.
            .padding(top = 24.dp, bottom = 24.dp)
    ) {
        Brander()
        Spacer(Modifier.height(20.dp))
        Badges(
            eventCount = events.size,
            albumCount = albumCount,
            onEventsClick = onEventsClick,
            onGalleryClick = onGalleryClick,
            onCommunityClick = onCommunityClick
        )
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
        FeatureGrid(
            onEventsClick = onEventsClick,
            onCommunityClick = onCommunityClick,
            onStudioClick = onStudioClick
        )
        Spacer(Modifier.height(20.dp))
        OurMission()
        Spacer(Modifier.height(20.dp))
        LaunchNoticeCard()
        Spacer(Modifier.height(24.dp))
        SocialLinks()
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
            lineHeight = 34.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Badges(
    eventCount: Int,
    albumCount: Int,
    onEventsClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onCommunityClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        // Equal heights, for the same reason as the feature cards below.
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        BadgeCard(
            // A headline figure, not a live count. The app deliberately does not
            // count user accounts: the security rules stop anyone reading other
            // people's documents, and that is worth more than an accurate badge.
            number = "200+",
            label = stringResource(R.string.subscribers),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            // The members are the community, so that is where this leads.
            onClick = onCommunityClick
        )

        BadgeCard(
            number = if (eventCount > 0) "$eventCount" else "-",
            label = stringResource(R.string.events),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = onEventsClick
        )

        // Was "1+ Years": true, but a fact with nothing behind it. Albums is a real
        // count of a real screen, so the badge now says something and goes somewhere.
        BadgeCard(
            number = if (albumCount > 0) "$albumCount" else "-",
            label = stringResource(R.string.albums),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = onGalleryClick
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
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.not_registered_yet),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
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
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = localised(event.title, event.titleMl),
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
                text = stringResource(R.string.day_and_time, event.day, event.time),
                color = MaterialTheme.colorScheme.primary
            )

            booking?.selectedTimeSlot?.takeIf { it.isNotEmpty() }?.let { slot ->
                Spacer(Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.your_slot, slot),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }

            booking?.status?.takeIf { it.isNotEmpty() }?.let { status ->
                Text(
                    text = stringResource(R.string.status_line, BookingStatus.labelOf(status)),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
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
                },
                // On the Text, not on the SpanStyle above: a span cannot carry a line
                // height, and one heading line of 24sp needs more room than the 24sp
                // this would otherwise inherit.
                lineHeight = 30.sp
            )
        }
    }
}

@Composable
fun FeatureGrid(
    onEventsClick: () -> Unit,
    onCommunityClick: () -> Unit,
    onStudioClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            // IntrinsicSize.Min measures the row against the taller of the two
            // cards, and fillMaxHeight below stretches the shorter one to match.
            // Without it each card is only as tall as its own text, so a title
            // that wraps to three lines in Malayalam leaves its neighbour short
            // and the pair no longer line up along the bottom.
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                title = stringResource(R.string.feature_music_title),
                subtitle = stringResource(R.string.feature_music_subtitle),
                icon = Icons.Default.MusicNote,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                // The classes are the karaoke batches, which live on the Events tab.
                onClick = onEventsClick
            )

            FeatureCard(
                title = stringResource(R.string.feature_events_title),
                subtitle = stringResource(R.string.feature_events_subtitle),
                icon = Icons.Default.CalendarMonth,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onEventsClick
            )
        }

        Row(
            // IntrinsicSize.Min measures the row against the taller of the two
            // cards, and fillMaxHeight below stretches the shorter one to match.
            // Without it each card is only as tall as its own text, so a title
            // that wraps to three lines in Malayalam leaves its neighbour short
            // and the pair no longer line up along the bottom.
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                title = stringResource(R.string.feature_community_title),
                subtitle = stringResource(R.string.feature_community_subtitle),
                icon = Icons.Default.Groups,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onCommunityClick
            )

            // Was "Growth / Develop your talent": a sentiment with nothing behind it.
            // Studio hire is a real thing the app does and had no card at all.
            FeatureCard(
                title = stringResource(R.string.feature_studio_title),
                subtitle = stringResource(R.string.feature_studio_subtitle),
                icon = Icons.Default.Mic,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onStudioClick
            )
        }
    }
}

@Composable
fun FeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            // One fixed height for all four, so the grid reads as a set rather than as
            // four cards that happen to sit near each other. A minimum height only
            // matched the two cards within a row; the two rows still differed.
            //
            // 175dp is the worst case measured, not a guess: 28 padding + 48 icon +
            // 12 gap + 48 title (two lines at 24sp) + 4 + 34 subtitle (two lines at
            // 17sp) = 174. The maxLines below are what keep any translation inside it.
            .height(175.dp)
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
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
                // Fills the card, which the row has already given a definite height.
                // That is what lets SpaceBetween push the title block to the bottom:
                // with an unbounded height it would have nothing to space out and the
                // text would sit under the icon with a gap beneath it.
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

            Column(
                // A guaranteed gap under the icon. SpaceBetween only hands out space
                // that is left over, so on a card whose text fills the height exactly
                // there is none left and the title sits against the icon above it.
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 17.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    // Two lines, which is what the fixed card height allows for. The
                    // one Malayalam subtitle that needed a third was shortened rather
                    // than making every card taller to suit it.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
                },
                lineHeight = 30.sp
            )
        }
    }
}

@Composable
fun BadgeCard(
    number: String,
    label: String,
    modifier: Modifier = Modifier,
    /** Null leaves the card inert; a badge with nowhere to go should not invite a tap. */
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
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
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 14.sp,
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
