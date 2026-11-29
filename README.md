# AskFaculty

An Android application for student–faculty communication, post-class doubt resolution, live session scheduling, and personalized study tracking.

## Features

- **Post-Class Doubt Resolution**: Students can post questions with subject tags and code snippets, upvote/bookmark doubts, and get instant AI-assisted explanations or faculty replies.
- **24/7 AI Tutor**: Multi-turn academic assistant tailored to both tech and non-tech backgrounds, with selectable latency/reasoning modes and an offline fallback.
- **Live Classes & MentorConnect**: Browse upcoming sessions, join Google Meet links, add sessions to Google Calendar, and book 1-on-1 mentor slots.
- **Progress Tracking**: Track resolved doubts, attended sessions, and personalized study recommendations.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3
- **Backend & Auth**: Firebase Authentication (Google Sign-In via Credential Manager), Cloud Firestore, Firebase App Check
- **Networking**: OkHttp, Kotlin Coroutines

## Setup

1. Clone the repository.
2. Copy `.env.example` to `.env` and add your `AI_API_KEY` (and optional `APP_ID` / `FIRESTORE_DATABASE_ID` overrides if using a custom Firebase setup).
3. Add your `google-services.json` to `app/google-services.json` (gitignored by default).
4. Open the project in Android Studio or run Gradle to build and run on an emulator or device.
