package com.example.kalakshetra.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Event
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R
import com.example.kalakshetra.ui.theme.localised

/**
 * One event, collapsed to its name by default and opened by tapping it.
 *
 * Four events with their full details each made the list several screens long, so
 * everything past the summary line is hidden until asked for. What stays visible is
 * what someone scanning the list is actually choosing between: the name, the kind of
 * event, and the day it runs.
 *
 * [expanded] is hoisted rather than remembered here. That lets the screen keep one card
 * open at a time, and it means the open card survives being scrolled out of view and
 * back -- a LazyColumn throws away the state of items it has scrolled past.
 */
@Composable
fun EventCard(
    event: Event,
    expanded: Boolean,
    onToggle: () -> Unit,
    onBookClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Points down when closed and up when open, turning rather than jumping.
    val chevronTurn by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevron"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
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
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )

            // The whole header is the hit target, not just the chevron: a 24dp arrow
            // is a small thing to ask someone to hit, and the row is already there.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localised(event.title, event.titleMl),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 22.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // The one detail worth keeping visible while closed.
                    Text(
                        text = localised(event.day, event.dayMl),
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                if (event.category.isNotEmpty()) {
                    CategoryBadge(text = categoryLabel(event.category))
                }

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.collapse else R.string.expand
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(24.dp)
                        .rotate(chevronTurn)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 16.dp
                    )
                ) {
                    Text(
                        text = localised(event.description, event.descriptionMl),
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    DetailRow(
                        icon = Icons.Default.CalendarToday,
                        text = localised(event.day, event.dayMl)
                    )
                    DetailRow(
                        icon = Icons.Default.AccessTime,
                        text = localised(event.time, event.timeMl)
                    )
                    DetailRow(
                        icon = Icons.Default.LocationOn,
                        text = localised(event.location, event.locationMl)
                    )

                    if (event.price > 0) {
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(
                                R.string.participation_fee,
                                event.price
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (event.bookable && event.totalSeats > 0) {
                        Spacer(modifier = Modifier.height(4.dp))

                        // Total capacity, not live availability: seats left depend on
                        // which occurrence you are booking, so the form shows that
                        // per slot.
                        Text(
                            text = stringResource(
                                R.string.seats_in_event,
                                event.totalSeats
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    if (event.bookable) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = onBookClick,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.register),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Translates the badge on an event card.
 *
 * The category is free text in Firestore, so it cannot be a string resource: it is
 * whatever the owner typed. These are the words actually in use, and anything else is
 * shown exactly as typed, which is better than showing nothing.
 */
@Composable
private fun categoryLabel(category: String): String = when (category.trim().lowercase()) {
    "live stream" -> stringResource(R.string.category_live_stream)
    "weekly" -> stringResource(R.string.category_weekly)
    "monthly" -> stringResource(R.string.category_monthly)
    "special" -> stringResource(R.string.category_special)
    "interview" -> stringResource(R.string.category_interview)
    else -> category
}

@Composable
private fun CategoryBadge(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.padding(horizontal = 5.dp))

        Text(
            text = text,
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}
