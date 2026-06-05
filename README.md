# Kalakshetra Events Hub

Kalakshetra Events Hub is a modern Android application built using **Kotlin** and **Jetpack Compose** for Kalakshetra, an events and cultural activities business. The app is designed to help users explore upcoming events, view live event details, browse gallery content, make bookings, and access contact information in one place.

---

## Features

- Home screen with Kalakshetra branding
- Upcoming live event highlight
- Event badges for students, events, and years
- Mission and about sections
- Event data model using Kotlin data classes
- Repository-based event data access
- Reusable Jetpack Compose UI components
- Custom black-and-gold Material 3 theme
- Responsive scrollable layout

Planned features:

- Events page
- Gallery page
- Booking page
- Contact page
- Event details screen
- Bottom navigation
- Firebase integration
- Online booking support
- Admin event management

---

## Tech Stack

- **Language:** Kotlin
- **Framework:** Android Jetpack Compose
- **UI:** Material 3
- **Architecture:** Simple 3-layer data structure
- **IDE:** Android Studio
- **Version Control:** Git and GitHub

---

## Project Structure

```text
com.example.kalakshetra
│
├── data
│   ├── model
│   │   └── Event.kt
│   │
│   ├── source
│   │   └── EventDataSource.kt
│   │
│   └── repository
│       └── EventRepository.kt
│
├── ui
│   ├── theme
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   │
│   ├── screens
│   │   └── HomeScreen.kt
│   │
│   └── components
│       ├── Brander.kt
│       ├── Badges.kt
│       ├── NextLiveEvent.kt
│       ├── AboutUsCard.kt
│       └── OurMission.kt
│
└── MainActivity.kt