package com.example.kalakshetra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.KaraokeRates
import com.example.kalakshetra.data.repository.EventRepository
import com.example.kalakshetra.data.repository.PricingRepository
import com.example.kalakshetra.ui.components.EventCard
import com.example.kalakshetra.ui.components.LoadingRow
import androidx.activity.compose.BackHandler
import com.example.kalakshetra.data.model.KaraokeBatches
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R

@Composable
fun EventsScreen(
    modifier: Modifier = Modifier
) {
    val eventRepository = remember { EventRepository() }
    val pricingRepository = remember { PricingRepository() }

    var events by remember { mutableStateOf<List<Event>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var selectedEvent by remember { mutableStateOf<Event?>(null) }
    var showKaraokeMembership by remember { mutableStateOf(false) }

    // Which event card is open, by id. Held here rather than inside the card so that
    // only one is open at a time, and so it is not lost when the LazyColumn recycles
    // a card that has scrolled off screen. Null means all closed, which is the state
    // the list opens in.
    var expandedEventId by remember { mutableStateOf<String?>(null) }

    // Only used for the fee line on the karaoke card, so a failure here is silent:
    // the card falls back to inviting a tap rather than blocking the events list.
    var karaokeRates by remember { mutableStateOf(KaraokeRates()) }

    LaunchedEffect(Unit) {
        pricingRepository.getKaraokeRates(
            onSuccess = { karaokeRates = it },
            onError = { }
        )

        eventRepository.getEvents(
            onSuccess = {
                events = it
                isLoading = false
            },
            onError = {
                errorMessage = it
                isLoading = false
            }
        )
    }

    // These sub-screens are shown by a flag rather than being navigation
    // destinations, so the system Back button knows nothing about them: without this
    // it pops the whole Events tab and leaves the screen the person was reading. Each
    // handler does exactly what the "Back" in the screen's own header does.
    BackHandler(enabled = selectedEvent != null) { selectedEvent = null }

    BackHandler(enabled = showKaraokeMembership) { showKaraokeMembership = false }

    val event = selectedEvent

    if (event != null) {
        EventBookingScreen(
            event = event,
            onBackClick = { selectedEvent = null },
            modifier = modifier
        )
        return
    }

    if (showKaraokeMembership) {
        KaraokeMembershipScreen(
            onBackClick = { showKaraokeMembership = false },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Horizontal only. A bottom inset here is dead space the list can never
            // scroll into, which is what left a gap above the nav bar.
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        // 24dp at the bottom like the other screens; 8dp left the last card almost
        // against the nav bar at the end of the list.
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.events_registration),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 28.sp,
                lineHeight = 39.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.events_subtitle),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        }

        item {
            KaraokeBatchesCard(
                rates = karaokeRates,
                onClick = { showKaraokeMembership = true }
            )
        }

        when {
            isLoading -> item {
                LoadingRow(text = stringResource(R.string.loading_events))
            }

            errorMessage.isNotEmpty() -> item {
                StatusText(
                    text = errorMessage,
                    isError = true
                )
            }

            events.isEmpty() -> item {
                StatusText(text = stringResource(R.string.no_events_open))
            }

            else -> items(events) { eventItem ->
                EventCard(
                    event = eventItem,
                    expanded = expandedEventId == eventItem.id,
                    // One open at a time. The point of collapsing was to make the
                    // list scannable, and four cards open at once undoes that.
                    onToggle = {
                        expandedEventId = if (expandedEventId == eventItem.id) {
                            null
                        } else {
                            eventItem.id
                        }
                    },
                    onBookClick = { selectedEvent = eventItem }
                )
            }
        }
    }
}

/**
 * Entry point to the karaoke membership flow. Batches are a recurring membership rather
 * than a one-off registration, so they sit apart from the event cards.
 */
@Composable
private fun KaraokeBatchesCard(
    rates: KaraokeRates,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.karaoke_batches_title),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 20.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.karaoke_batches_days),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )

            // Read from KaraokeBatches rather than written out here, so the times on
            // this card cannot drift from the ones on the batch picker.
            KaraokeBatches.all.forEach { batch ->
                Text(
                    text = stringResource(
                        R.string.batch_and_timing,
                        stringResource(batch.nameRes),
                        batch.timing
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }

            Text(
                text = if (rates.isLoaded) {
                    stringResource(
                        R.string.admission_plus_monthly,
                        rates.admissionFee,
                        rates.monthlyFee
                    )
                } else {
                    // Rather than a confident wrong number while the rates load.
                    stringResource(R.string.tap_to_see_fees)
                },
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = stringResource(R.string.tap_to_join_membership),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatusText(
    text: String,
    isError: Boolean = false
) {
    Text(
        text = text,
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.secondary
        },
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
}
