# Journal

A minimalist, offline-first Android journaling app built with Kotlin and Jetpack Compose.

Open the app, write about your day, and keep your streak alive — no clutter, no accounts, no cloud.

## Download

Get the latest APK from the **[Releases](../../releases/latest)** page (Android 8.0+):

1. Open **[Latest Release](../../releases/latest)**
2. Download `Journal-v*.apk`
3. Open the file on your Android device to install

## Features

- **Distraction-free daily view** — Opens directly on today (`Day 1`, `Day 2`, …) with a borderless, full-screen dark writing canvas and automatic saving.
- **Streak tracking** — Counts consecutive days with a journal entry or rating, including current streak, longest streak, total days logged, and average mood.
- **Daily mood level (1–5)** — Rate each day from `1` to `5` with color-coded badges shown across your day overview.
- **Slide-out overview** — Access all past days, today's rating, and daily tasks from the top-left menu.
- **Goals & recurring tasks** — Create and edit goals with optional calendar deadlines and live countdowns, plus weekday-scheduled tasks (e.g. every Tuesday & Thursday) that appear automatically on matching days.
- **100% local & private** — All data is stored locally in private app storage with no network access or permissions required.

## Tech Stack

- **Kotlin** & **Jetpack Compose** (Material 3, Dark Theme, Adaptive Vector Icon)
- **MVVM** (`AndroidViewModel` + `StateFlow`)
- **kotlinx.serialization** for atomic local JSON persistence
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
