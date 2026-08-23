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
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Text(
                text = "Events Registration",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Explore Kalakshetra programs and register your participation.",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp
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
                LoadingRow(text = "Loading events...")
            }

            errorMessage.isNotEmpty() -> item {
                StatusText(
                    text = errorMessage,
                    isError = true
                )
            }

            events.isEmpty() -> item {
                StatusText(text = "No events are open for registration right now.")
            }

            else -> items(events) { eventItem ->
                EventCard(
                    event = eventItem,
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
                text = "Karaoke Practice Batches",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "General and Pink batches, every Tuesday and Friday.",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp
            )

            Text(
                text = if (rates.isLoaded) {
                    "₹${rates.admissionFee} admission + ₹${rates.monthlyFee} monthly"
                } else {
                    // Rather than a confident wrong number while the rates load.
                    "Tap to see fees"
                },
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "Tap to join or manage membership →",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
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
        fontSize = 14.sp
    )
}
