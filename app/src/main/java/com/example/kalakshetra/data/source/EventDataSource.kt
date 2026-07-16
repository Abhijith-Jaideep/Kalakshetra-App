package com.example.kalakshetra.data.source

import com.example.kalakshetra.data.model.Event

object EventDataSource {
    val events = listOf(
        Event(
            id = 1,
            title = "Aarkum Paadam",
            description = "A live music event for the Kalakshetra community.",
            day = "Every Sunday",
            time = "4:00 PM",
            location = "Kalakshetra Hall",
            category = "Music",
            isLive = true,
            registrationCount = 0,
            registrationLimit = 25
        ),
        Event(
            id = 2,
            title = "Classical Music Night",
            description = "An evening of classical music performances.",
            day = "Friday",
            time = "6:30 PM",
            location = "Main Hall",
            category = "Music",
            isLive = false,
            registrationCount = 0,
            registrationLimit = 25
        ),
        Event(
            id = 3,
            title = "Dance Workshop",
            description = "Beginner-friendly cultural dance workshop.",
            day = "Saturday",
            time = "11:00 AM",
            location = "Studio Room",
            category = "Dance",
            isLive = false,
            registrationCount = 0,
            registrationLimit = 25
        )
    )
}