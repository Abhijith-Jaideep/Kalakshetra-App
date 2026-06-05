package com.example.kalakshetra.data.repository

import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.source.EventDataSource

class EventRepository {

    fun getEvents(): List<Event> {
        return EventDataSource.events
    }

    fun getNextLiveEvent(): Event? {
        return EventDataSource.events.find { it.isLive }
    }
}