# RemindSphere

Android personal reminder app with exact alarms, geofencing, offline-first sync, and Material 3 UI.

## Features
- Full CRUD note management with user data isolation
- Exact alarm scheduling (AlarmManager, Android 12+ permission handling)
- Interactive notifications with custom sound selection
- Geofence-based reminders
- Offline-first sync with Supabase (local caching + auto sync)
- Modern Material 3 UI/UX

## Tech Stack
- Kotlin, Jetpack Compose, MVVM
- Supabase (Auth & PostgreSQL CRUD)
- AlarmManager, ConnectivityManager, Geofencing API

## How to Build
1. Clone the repo
2. Configure Supabase URL & publishable key in `SupabaseClient.kt` (or `local.properties`)
3. Open in Android Studio and run

## APK / Demo
- APK: https://drive.google.com/file/d/1aKVT2q7B-e-gYUtIGNqyrIleBzlIkocL/view?usp=sharing
- Manual: https://docs.google.com/document/d/1C8ZcRHGvg2dUUCYhwBkh-pqU0PSkwqbA/edit?usp=sharing&ouid=109556287354301264285&rtpof=true&sd=true
