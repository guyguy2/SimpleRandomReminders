# Simple Random Reminders

An Android app that delivers your custom reminder messages at random times throughout the day. Set a time window, choose how many reminders you want, pick which days to receive them — and let the app handle the rest.

Inspired by the iOS app "Yapp Random Reminders". Fully free, offline-first, no ads, no accounts, and no internet permission required.

- **Status:** In development (preparing for Google Play)
- **Privacy Policy:** [guyguy2.github.io/SimpleRandomReminders/privacy.html](https://guyguy2.github.io/SimpleRandomReminders/privacy.html)

---

## Screenshots

| Home | Editor | Quotes | Settings |
|------|--------|--------|----------|
| ![Home](screenshots/home.png) | ![Editor](screenshots/editor.png) | ![Quotes](screenshots/quotes.png) | ![Settings](screenshots/settings.png) |

---

## Features

- **Random scheduling** — Notifications fire at random times within a configurable window (e.g., 9:00 AM–9:00 PM)
- **Frequency control** — 1 to 9 reminders per day per reminder
- **Active days** — Choose which days of the week each reminder is active (with quick presets for Every day, Weekdays, and Weekends)
- **Color coding & optional emoji icons** — Assign colors and optional single-emoji icon badges to reminders (displayed on cards, quick presets, and notification titles)
- **Quick presets & rotating quote reminders** — Start fast with 10 curated presets (4 paused first-launch starters) or turn any quote pack into a rotating reminder that delivers a fresh quote each notification
- **Action items** — Attach yes/no questions to a reminder, answerable directly from the notification
- **Custom notification sounds** — Per-reminder sound selection with live notification preview
- **On-device quotes library** — Browse 7 bundled JSON quote packs (145 curated quotes across Motivation, Positivity, Mindfulness, Health, Gratitude, Stoic Wisdom, and Habits & Focus) and add individual quotes or whole packs in 1 tap
- **Home screen widget** — Glance widget showing a random active reminder
- **Search and sort** — Search by text, sort by date, color, or alphabetically
- **JSON backup & PDF export** — Export and import your reminders as JSON, or export a formatted PDF
- **Adaptive Material 3 UI** — Supports phones, tablets/foldables, System/Light/Dark themes, Material You dynamic color, and edge-to-edge layout

## Privacy

All data stays on your device. No accounts, no cloud sync, no analytics, no tracking, and no internet permission. See the full [Privacy Policy](https://guyguy2.github.io/SimpleRandomReminders/privacy.html).

## Requirements

- Android 12 (API 31) or higher (`compileSdk 37.1`, `targetSdk 36`)

## Tech Stack

- Kotlin `2.4.21` + Jetpack Compose (BOM `2026.11.01`)
- Material 3 / Material You + `core-splashscreen`
- Room `2.8.5` (local database, KSP)
- Hilt `2.60.1` (dependency injection)
- DataStore Preferences `1.3.0`
- AlarmManager (exact alarm scheduling)
- Glance `1.2.0` (home screen widget)
- Navigation Compose `2.10.2` (type-safe routes with `kotlinx.serialization`)
- AGP `9.5.3` + Gradle `9.9.3` + Gradle Play Publisher `4.1.2`

## Building & Testing

Requires JDK 17+ locally (CI runs on Temurin JDK 21).

```bash
# Run unit tests, lint, and assemble debug APK
./gradlew testDebugUnitTest lintDebug assembleDebug

# Unit tests only (JVM, no device required)
./gradlew testDebugUnitTest

# Release APK (R8-minified; unsigned unless keystore.properties or ANDROID_KEYSTORE_* env vars are set)
./gradlew assembleRelease

# Release App Bundle (signed when keystore.properties or ANDROID_KEYSTORE_* env vars are set)
./gradlew lintRelease bundleRelease -PversionCode=1 -PversionName=1.0.0
```

## Architecture

Single-module `:app` project with MVVM + Repository pattern.

```text
app/src/main/java/com/happypuppy/simplerandomreminders/
├── MainActivity.kt        # Edge-to-edge entry point, splash screen, permissions
├── YappApplication.kt     # Hilt application class
├── data/                  # Room database, DAOs, DataStore, repository implementations
├── domain/                # Pure Kotlin models, random time generator, scheduler interfaces
├── di/                    # Hilt modules (AppModule, RepositoryModule)
├── notification/          # AlarmManager scheduling, boot receiver, notification management
├── widget/                # Glance home screen widget
├── util/                  # PDF export, JSON backup utilities
└── ui/
    ├── navigation/        # Type-safe Compose Navigation routes & graph
    ├── screen/            # Home, Editor, Quotes, and Settings screens + ViewModels
    ├── components/        # Reusable UI components (YappTopBar, ConfirmationDialog)
    └── theme/             # Material 3 colors, typography, shapes, theme
```

## License

[MIT](LICENSE)
