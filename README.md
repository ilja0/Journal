# Journal

A minimalist, encrypted, offline-first Android journaling app built with Kotlin and Jetpack Compose.

Open the app, write about your day, and keep your streak alive — no clutter, no accounts, no cloud.

## Download

Get the latest APK from the **[Releases](../../releases/latest)** page (Android 8.0+):

1. Open **[Latest Release](../../releases/latest)**
2. Download `Journal-v*.apk`
3. Open the file on your Android device to install

## Features

- **Distraction-free daily view** — Opens directly on today (`Day 1`, `Day 2`, …) with a borderless, full-screen dark writing canvas and automatic saving.
- **Encrypted photos** — Attach photos to daily entries and goals using Android's system photo picker (no storage permissions needed), stored locally and encrypted with AES-256-GCM.
- **Streak tracking** — Counts consecutive days with a journal entry, photo, or rating, including current streak, longest streak, total days logged, and average mood.
- **Daily mood level (1–5)** — Rate each day from `1` to `5` with color-coded badges shown across your day overview.
- **Goals & recurring tasks** — Create and edit goals with optional calendar deadlines, live countdowns, and photos, plus weekday-scheduled tasks (e.g. every Tuesday & Thursday) that appear automatically on matching days.
- **Security & privacy** — All journal data and photos are encrypted on-device with **AES-256-GCM** via the Android Keystore (`allowBackup="false"`), with optional **Biometric / PIN app lock** and screenshot protection (`FLAG_SECURE`).
- **Daily reminders** — Optional daily notification at any custom time you choose, automatically rescheduled after device reboots.
- **In-app update checker** — Checks GitHub Releases for newer versions and lets you download updates directly from inside the app.

## Tech Stack

- **Kotlin** & **Jetpack Compose** (Material 3, Dark Theme, Adaptive Vector Icon)
- **Android Keystore (AES-256-GCM)** & **AndroidX Biometric**
- **MVVM** (`AndroidViewModel` + `StateFlow`)
- **kotlinx.serialization** for atomic encrypted JSON persistence
- **Gradle 9.1** / **AGP 9.0** (`minSdk 26`, `compileSdk 36`)

## Build from Source

Requires **JDK 17+** and **Android SDK (API 36)**.

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## License

Licensed under the [MIT License](LICENSE).
