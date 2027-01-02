# Journal

A minimalist, encrypted, offline-first journaling app for **Android** and **iOS** — built natively with **Kotlin / Jetpack Compose** and **Swift / SwiftUI**.

Open the app, write about your day, and keep your streak alive — no clutter, no accounts, no cloud.

## Download

Get the latest release from the **[Releases](../../releases/latest)** page:

### Android (8.0+)
1. Open **[Latest Release](../../releases/latest)**
2. Download `Journal-v*.apk`
3. Open the file on your Android device to install (future updates can be installed directly inside the app)

### iOS (16.0+)
1. Open **[Latest Release](../../releases/latest)**
2. Download `Journal-v*.ipa`
3. Install on your iPhone using **AltStore**, **SideStore**, or **Sideloadly** — or build directly from `ios/` in Xcode

## Features

- **Distraction-free daily view** — Opens directly on today (`Day 1`, `Day 2`, …) with a borderless, full-screen dark writing canvas and automatic saving.
- **Encrypted photos** — Attach photos to daily entries and goals using the system photo picker (automatic orientation handling, no storage permissions needed), stored locally and encrypted with AES-256-GCM.
- **Streak tracking** — Counts consecutive days with a journal entry, photo, or rating, including current streak, longest streak, total days logged, and average mood.
- **Daily mood level (1–5)** — Rate each day from `1` to `5` with color-coded badges shown across your day overview.
- **Goals & recurring tasks** — Create and edit goals with optional calendar deadlines, live countdowns, and photos, plus weekday-scheduled tasks (e.g. every Tuesday & Thursday) that appear automatically on matching days.
- **Security & privacy** — All journal data and photos are encrypted on-device with **AES-256-GCM** (Android Keystore / iOS Keychain), with optional **Fingerprint / Face ID / PIN app lock**.
- **Daily reminders** — Optional daily notification at any custom time you choose.
- **In-app update checker** — Checks GitHub Releases for newer versions (with 1-tap in-app self-updates on Android).

## Tech Stack

- **Android (`app/`)**: Kotlin, Jetpack Compose (Material 3), Android Keystore (AES-256-GCM), AndroidX Biometric, Gradle 9.1 / AGP 9.0 (`minSdk 26`, `compileSdk 36`)
- **iOS (`ios/`)**: Swift, SwiftUI, CryptoKit + Keychain (AES-256-GCM), LocalAuthentication (Face ID / Touch ID), PhotosUI, UserNotifications (`iOS 16+`, XcodeGen)

## Build from Source

### Android
Requires **JDK 17+** and **Android SDK (API 36)**.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

### iOS
Requires **macOS**, **Xcode 16+**, and **XcodeGen** (`brew install xcodegen`).

```bash
cd ios
xcodegen generate
open Journal.xcodeproj
```

## License

Licensed under the [MIT License](LICENSE).
