package com.example.kalakshetra.data.source

import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.EventSlot
import com.example.kalakshetra.data.model.Recurrence
import java.util.Calendar

/**
 * Local fallback events, used only when the Firestore "events" collection is empty or
 * unreachable. Once real events are added in Firestore this is never read.
 *
 * Karaoke practice batches are deliberately absent: they are memberships, not one-off
 * registrations, and live in KaraokeBatches instead.
 *
 * Delete this object (and the fallback in EventRepository) once Firestore is populated.
 */
object EventDataSource {
    val events = listOf(
        Event(
            id = "aarkum-paadam",
            title = "Aarkum Paadam",
            description = "Live music program with YouTube streaming, open to all.",
            day = "Every Sunday",
            time = "10:00 AM - 1:00 PM and 2:00 PM - 5:00 PM",
            location = "Main Stage",
            category = "Live Stream",
            live = true,
            bookable = true,
            price = 100,
            slots = mapOf(
                "slot1" to EventSlot(label = "10:00 AM - 1:00 PM", limit = 15),
                "slot2" to EventSlot(label = "2:00 PM - 5:00 PM", limit = 20)
            ),
            recurrence = Recurrence.WEEKLY,
            dayOfWeek = Calendar.SUNDAY,
            sortOrder = 1
        ),
        Event(
            id = "ganamela",
            title = "Ganamela",
            description = "Monthly music gathering with a limited performer line-up.",
            day = "Every 2nd Saturday",
            time = "2:00 PM - 5:00 PM",
            location = "Main Stage",
            category = "Monthly",
            live = false,
            bookable = true,
            price = 600,
            slots = mapOf(
                "slot1" to EventSlot(
                    label = "2:00 PM - 5:00 PM",
                    limit = 10,
                    maleLimit = 6,
                    femaleLimit = 4
                )
            ),
            recurrence = Recurrence.MONTHLY_NTH_WEEKDAY,
            dayOfWeek = Calendar.SATURDAY,
            weekOfMonth = 2,
            sortOrder = 2
        ),
        Event(
            id = "special-event",
            title = "Special Event",
            description = "Occasional special programs with limited participation.",
            day = "Announced monthly",
            time = "2:00 PM - 5:00 PM",
            location = "Main Stage",
            category = "Special",
            live = false,
            bookable = true,
            price = 600,
            slots = mapOf(
                "slot1" to EventSlot(label = "2:00 PM - 5:00 PM", limit = 10)
            ),
            sortOrder = 3
        ),
        Event(
            id = "kelkkatha-shabdam",
            title = "Kelkkatha Shabdam",
            description = "One hour interview program, recorded for broadcast.",
            day = "By appointment",
            time = "1 hour",
            location = "Studio",
            category = "Interview",
            live = false,
            bookable = true,
            price = 5000,
            slots = mapOf(
                "slot1" to EventSlot(label = "1 hour session", limit = 1)
            ),
            sortOrder = 4
        )
    )
}

