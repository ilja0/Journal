# 🔥 Journal

A minimalist, 100% offline **Android journaling app** with a clean dark UI — built with **Kotlin** and **Jetpack Compose**.

Open the app, start writing, keep your streak alive. No clutter, no accounts, no cloud.

---

## 📥 Download

Download the latest `.apk` directly from the **[Releases](../../releases/latest)** page and install it on any Android 8.0+ device.

1. Open **[Latest Release](../../releases/latest)**
2. Download `Journal-v*.apk`
3. Tap the downloaded file on your Android phone to install

---

## ✨ Features

- **Distraction-Free Full-Screen Writing**
  - Opens directly to today (`Day 1`, `Day 2`, …) with the current date and a borderless, full-screen dark writing canvas.
  - Auto-saves as you type — reopening the app on the same day picks up right where you left off.
- **Flame Streak 🔥**
  - Tracks consecutive days with a journal entry or daily rating, including current streak, longest streak, total days logged, and average mood level.
- **Daily Rating (1–5)**
  - Rate each day from `1` (tough) to `5` (great) with color-coded level badges visible right inside the day overview.
- **Slide-Out Menu & Day Overview**
  - Tap the top-left menu icon to access your daily rating, today's scheduled tasks, goals, and a scrollable overview of all past days.
- **Goals with Deadlines & Recurring Tasks**
  - Create and edit personal goals with optional **deadlines** (calendar date picker) and live countdowns (*days left*, *due today*, *overdue*).
  - Schedule recurring tasks for specific weekdays (e.g., *"30 min workout"* every **Tue & Thu**) — they automatically appear on matching days to check off.
- **100% Offline & Private**
  - All data is stored locally as an atomic JSON file in private app storage. No servers, no tracking, no permissions required.

---

## 🛠️ Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3, Clean Dark Theme, Adaptive Vector Icon)
- **Architecture:** MVVM (`AndroidViewModel` + `StateFlow`)
- **Persistence:** `kotlinx.serialization` (atomic local JSON storage in `filesDir`)
- **Build:** Gradle 9.1 / Android Gradle Plugin 9.0 / `compileSdk 36` / `minSdk 26` (Android 8.0+)

---

## 🚀 Building from Source

### Prerequisites
- JDK 17+ (or JDK 25)
- Android SDK (API 36)

### Run Tests & Build APK
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

The generated APK can be found at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 📂 Project Structure

```text
app/src/main/kotlin/com/iljas/journal/
├── MainActivity.kt                  # Entry point & edge-to-edge dark system bars
├── data/
│   ├── JournalModels.kt             # Data models (entries, goals, recurring tasks)
│   ├── JournalLogic.kt              # Day numbering, streak, weekday & deadline logic
│   └── JournalRepository.kt         # Local atomic JSON persistence
└── ui/
    ├── JournalApp.kt                # Navigation drawer & screen transitions
    ├── JournalViewModel.kt          # UI state & actions
    ├── screens/
    │   ├── DailyJournalScreen.kt    # Minimalist full-screen daily writing view
    │   ├── JournalDrawerContent.kt  # Menu with 1–5 rating, daily tasks & day overview
    │   └── GoalsAndTasksScreen.kt   # Goals (with deadlines) & recurring tasks manager
    └── theme/
        ├── Color.kt                 # Clean dark palette & mood colors
        ├── Type.kt                  # Typography
        └── Theme.kt                 # Material 3 dark theme
```

---

## 📄 License

This project is open source and free to use, modify, and build upon.
