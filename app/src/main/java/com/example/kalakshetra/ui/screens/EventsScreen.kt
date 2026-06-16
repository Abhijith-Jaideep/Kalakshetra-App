package com.example.kalakshetra.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.repository.EventRepository
import com.example.kalakshetra.ui.components.EventCard

@Composable
fun EventsScreen()
{
    val eventList: List<Event> = EventRepository().getEvents()
    Column(
        modifier = Modifier
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(R.string.events),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp
        )
        Text(
            text = stringResource(R.string.Regular_programs_and_activities),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        LazyColumn() {
            items(eventList) { event ->
                EventCard(event = event)
            }
        }
    }
}