# 🔥 Journal

Eine minimalistische, 100 % offline-fähige **Android Journal-App** im Clean Dark Mode – gebaut mit **Kotlin** & **Jetpack Compose**.

Öffnen, losschreiben, Serie halten. Ohne Ablenkung, ohne Account, ohne Cloud.

---

## ✨ Features

- **Minimalistisches Vollbild-Tagebuch**
  - Beim Öffnen der App landest du direkt auf dem heutigen Tag (`Tag 1`, am nächsten Tag `Tag 2` usw.) mit Datum und einem komplett cleanen, randlosen Textfenster.
  - Automatisches Speichern beim Tippen – beim erneuten Öffnen am selben Tag schreibst du nahtlos weiter.
- **Flammen-Serie 🔥 (Streak)**
  - Zählt jeden aufeinanderfolgenden Tag mit Tagebucheintrag oder Bewertung hoch – inklusive Rekord-Serie, Gesamtanzahl an Tagen und Durchschnitts-Level.
- **Tages-Level (1–5)**
  - Bewerte jeden Tag von `1` (*Schwierig*) bis `5` (*Stark*). Das farbcodierte Level ist direkt in der Tage-Übersicht sichtbar.
- **Menü & Alle-Tage-Übersicht**
  - Über das Menü-Icon oben links öffnest du die Übersicht aller bisherigen Tage mit Tag-Nummer, Datum, Text-Vorschau, Level-Badge (1–5) und erledigten Aufgaben.
- **Ziele mit Deadline & wiederkehrende Aufgaben**
  - Lege persönliche Ziele an, bearbeite sie jederzeit und setze optionale **Deadlines** per Kalender-Auswahl inkl. Countdown (*„Noch X Tage“*, *„Heute fällig“*, *„Überfällig“*).
  - Erstelle wiederkehrende Tasks für bestimmte Wochentage (z. B. *„30 Minuten Sport“* jeden **Di & Do**) – sie erscheinen automatisch an den passenden Tagen zum Abhaken.
- **100 % Offline & Lokal**
  - Alle Daten werden lokal als JSON-Datei im privaten App-Speicher abgelegt. Keine Server, kein Tracking, keine Berechtigungen nötig.

---

## 🛠️ Tech Stack

- **Sprache:** Kotlin
- **UI:** Jetpack Compose (Material 3, Clean Dark Theme, Adaptive Vector Icon)
- **Architektur:** MVVM (`AndroidViewModel` + `StateFlow`)
- **Persistenz:** `kotlinx.serialization` (atomares JSON-Speichern in `filesDir`)
- **Build:** Gradle 9.1 / Android Gradle Plugin 9.0 / `compileSdk 36` / `minSdk 26` (Android 8.0+)

---

## 🚀 Selbst bauen

### Voraussetzungen
- JDK 17+ (oder JDK 25)
- Android SDK (API 36)

### Build & Tests
```bash
# Unit-Tests ausführen
./gradlew testDebugUnitTest

# Debug-APK bauen
./gradlew assembleDebug
```

Die fertige APK liegt anschließend unter:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 📂 Projektstruktur

```text
app/src/main/kotlin/com/iljas/journal/
├── MainActivity.kt                  # Entry Point & Edge-to-Edge Dark Setup
├── data/
│   ├── JournalModels.kt             # Datenmodelle (Entries, Goals, Tasks)
│   ├── JournalLogic.kt              # Tageszählung, Streak-, Wochentags- & Deadline-Logik
│   └── JournalRepository.kt         # Lokale, atomare JSON-Persistenz
└── ui/
    ├── JournalApp.kt                # Navigation Drawer & Screen-Übergänge
    ├── JournalViewModel.kt          # UI-State & Aktionen
    ├── screens/
    │   ├── DailyJournalScreen.kt    # Minimalistische Vollbild-Tagesansicht
    │   ├── JournalDrawerContent.kt  # Menü mit Level 1–5, Tages-Tasks & Tage-Übersicht
    │   └── GoalsAndTasksScreen.kt   # Ziele (mit Deadline) & wiederkehrende Aufgaben
    └── theme/
        ├── Color.kt                 # Clean Dark Farbpalette & Mood-Farben
        ├── Type.kt                  # Typografie
        └── Theme.kt                 # Material 3 Theme
```

---

## 📄 Lizenz

Dieses Projekt ist Open Source. Du kannst es frei nutzen, anpassen und weiterentwickeln.
