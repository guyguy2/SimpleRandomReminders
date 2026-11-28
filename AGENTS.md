# AGENTS.md

This file provides guidance to AI coding agents when working with code in this repository.

## Project

Simple Random Reminders (internal name: Yapp) is a single-module Android app (`:app`, package `com.happypuppy.simplerandomreminders`) that delivers custom reminder messages at random times within user-configured time windows, frequencies, and active days, with color coding, yes/no notification action items, a curated quotes library, JSON backup/PDF export, and a Glance home screen widget. Stack: Kotlin `2.4.21`, Jetpack Compose (BOM `2026.11.01`) + Material 3, `core-splashscreen 1.2.0`, Room `2.8.5` (KSP), Hilt `2.60.1`, DataStore Preferences `1.3.0`, Navigation Compose `2.10.2` (type-safe with `kotlinx.serialization`), Glance `1.2.0`, AlarmManager. Fully offline — no network layer or internet permission. `minSdk 31`, `compileSdk 37.1` (AGP `9.5.3`), `targetSdk 36`, Gradle `9.9.3`, JVM 17. Source root: `app/src/main/java/com/happypuppy/simplerandomreminders`.

## Commands

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug                            # local CI verification
./gradlew testDebugUnitTest                                                    # JVM unit tests only (no device needed)
./gradlew testDebugUnitTest --tests "com.happypuppy.simplerandomreminders.ui.screen.home.HomeViewModelTest"
./gradlew assembleRelease                                                      # R8-minified APK (unsigned unless keystore configured)
./gradlew lintRelease bundleRelease -PversionCode=N -PversionName=X.Y.Z        # release AAB (needs signing config)
```

Instrumented tests (`app/src/androidTest`) run on an emulator only, never on a personal device. Never run bare `connectedDebugAndroidTest`, `connectedAndroidTest`, or bare `adb`; always target an explicit emulator serial:

```bash
./gradlew assembleDebug assembleDebugAndroidTest
adb -s emulator-5562 install -r -t app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5562 install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5562 shell am instrument -w -r com.happypuppy.simplerandomreminders.test/androidx.test.runner.AndroidJUnitRunner
```

When multiple agents or sessions share the `Pixel_10` AVD, start each instance with `-read-only` on its own port (`5562` default for Simple Random Reminders; `5554` Day Counter; `5556` Speech Timer; `5558` Memory Lights; `5560` Math X-Ray).

## Agent Workflow & Tooling

- **Use subagents as needed:** Delegate parallel codebase research, independent code/architecture reviews, or multi-file analysis to subagents to keep the main context focused; pass bounded scope and concrete deliverables.
- **Use the `android` CLI when needed:** Use `android docs`, `android preview`, `android analyze`, `android emulator`/`device`/`run`/`install`, and `android screen`/`layout`/`input` proactively.
- **Use the `Pixel_10` emulator for testing as needed:** Verify UI changes, accessibility, large font scale (`2.0x`), reduced motion (`animator_duration_scale == 0`), and R8-minified release builds on `Pixel_10` before shipping. Always pass `-s emulator-5562` and use `-read-only` for parallel instances.
- **Always prefer local CI/CD steps over GitHub Actions whenever possible:** Run verification, builds, emulator tests, releases, and promotion locally via `/Users/guy/dev/android/cicd` (`rex/pipeline.lua` and `scripts/local-*.sh`) rather than GitHub Actions.
- **Dependencies:** Never downgrade library versions; only upgrade. Before adding or updating any dependency (Kotlin, Jetpack, Android API, AGP, etc.), look up the latest version online via search or official docs.

## Android & UX Best Practices

Follow workspace skills `android-ux-design` (Material 3 tokens, typography, tonal colors, contrast, adaptive layouts, motion, testable UX guards) and `android-compose-ui` (state hoisting, stability, recomposition, semantics):
- Keep unidirectional data flow with immutable state and pure, testable domain helpers.
- Ensure `>= 48.dp × 48.dp` touch targets, non-color-only state cues, WCAG contrast (`>= 4.5:1` body/labels, `>= 3.0:1` large text/icons/borders), `2.0x` font scale, reduced-motion (`animator_duration_scale == 0`), and TalkBack semantics.
- Keep all user-visible strings, plurals, and content descriptions in `res/values/strings.xml` using XML entities (`&#169;`, `&#8211;`, `&#8230;`); never leak raw exceptions into UI.
- Maintain explicit `app/proguard-rules.pro` keep rules (Hilt, Room, `kotlinx.serialization`, `YappRoute`), `targetSdk >= 36`, 16 KB ELF alignment, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`, and clean semantic `versionName` (never commit hashes).

## Architecture

Single-module MVVM + Repository pattern:
- **Entry point (`MainActivity.kt`, `YappApplication.kt`):** `@HiltAndroidApp` application and `@AndroidEntryPoint` activity using `core-splashscreen`, edge-to-edge system bar polarity synced with active theme, first-frame preferences load hold, notification channel creation, and scheduling check.
- **Domain (`domain/`):** Pure Kotlin models (`Reminder`, `ActionItem`, `Quote`, `QuotePack`, `QuotePoolCategory`, `ReminderPreset`, `ReminderPresets`, `ReminderColor`, `SortMode`, `DarkModePreference`), `QuoteMessageResolver`, and scheduling (`RandomTimeGenerator`, `ReminderScheduler`, `ReminderSchedulerImpl`).
- **Data (`data/`):** Room database (`YappDatabase` v3 with `MIGRATION_1_2` + `MIGRATION_2_3` and exported schemas `1.json`–`3.json` under `app/schemas/`, entities, `ReminderWithActions` `@Relation`, DAOs), DataStore preferences (`PreferencesDataSource` / `UserPreferencesDataStore` with versioned `quotesPackVersion`), `BundledQuotesLoader` / `AssetBundledQuotesLoader` (loading 7 on-device JSON quote packs / 145 quotes from `assets/quote_packs/`), and repository implementations (`ReminderRepositoryImpl`, `QuoteRepositoryImpl`).
- **DI (`di/`):** Hilt modules (`AppModule`, `RepositoryModule`).
- **Notification (`notification/`):** `ReminderAlarmReceiver`, `BootReceiver`, `NotificationActionReceiver` (structured `goAsync()` + `SupervisorJob` scopes), `ReminderNotificationManager` (`NotificationPreviewer`, emoji-prefixed notification titles).
- **Widget (`widget/`):** Glance home screen widget (`ReminderWidget`, `ReminderWidgetReceiver`, `WidgetEntryPoint`).
- **Utilities (`util/`):** `PdfExporter`, `JsonBackupManager`, `ReminderBackupExporter`, `EmojiUtils` (`isSingleGrapheme`).
- **UI (`ui/`):**
  - `navigation/`: `YappNavGraph` with type-safe `@Serializable` `YappRoute` (`Home`, `Editor`, `Settings`, `Quotes`).
  - `screen/home/`, `screen/editor/`, `screen/quotes/`, `screen/settings/`: ViewModels, screens, and screen components (including `PresetsBottomSheet`, `EmojiIconPicker`).
  - `components/`: `YappTopBar`, `ConfirmationDialog`, `ReminderIconBadge`.
  - `theme/`: `Color.kt`, `Theme.kt` (`SimpleRandomRemindersTheme`), `Type.kt`, `Shape.kt`, `ReminderColorExt.kt`.

## Testing

- **JVM unit tests (`app/src/test`, `./gradlew testDebugUnitTest` — 86 tests):** `HomeViewModelTest`, `ReminderEditorViewModelTest`, `SettingsViewModelTest`, `QuotesViewModelTest`, `RandomTimeGeneratorTest`, `ReminderSchedulerImplTest`, `ReminderPresetsTest`, `QuoteMessageResolverTest`, `BundledQuotesLoaderTest`, `EmojiUtilsTest`, `ReminderNotificationManagerTest`, plus UX guard tests (`ThemeContrastTest`, `TypographyAndSurfaceTest`, `StringAndTokenGuardTest`). Uses fakes under `app/src/test/.../fake/`, `MainDispatcherRule`, `kotlinx-coroutines-test`, and Turbine.
- **Instrumented tests (`app/src/androidTest` — 7 tests):** Compose ATF (`ScreenAccessibilityTest` covering Home, Editor + EmojiIconPicker, Quotes + 1-tap rotating pack flow, Presets sheet, Settings) and `ExampleInstrumentedTest`. Run on `Pixel_10` via `-s emulator-5562`.

## Build, versioning and release

- `versionCode` / `versionName` default to `1` / `"1.0"` in `app/build.gradle.kts` and are overridden by `-PversionCode`/`-PversionName` or `VERSION_CODE`/`VERSION_NAME` env vars. Always use clean semantic `versionName` (never commit hashes — see `../cicd/AGENTS.md`).
- Release builds enable R8 (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), `ndk.debugSymbolLevel = "SYMBOL_TABLE"`, and fail if `targetSdk < 36` (Play policy gate in `app/build.gradle.kts`). Debug builds enable pseudolocales (`en-XA`, `ar-XB`).
- Local signing reads `keystore.properties` (git-ignored) or `ANDROID_KEYSTORE_*` env vars; without them the release build is unsigned. Never commit keystores, `keystore.properties`, or service-account files.
- Gradle Play Publisher (`com.github.triplet.play`) is configured for keyless ADC auth (`internal` track, `COMPLETED`, app bundles). `app/src/main/play/release-notes/` is git-ignored.
- Room schema JSON snapshots are exported under `app/schemas/` and must remain committed.
- Dependency versions live in `gradle/libs.versions.toml`. Dependabot is configured in `.github/dependabot.yml`; GitHub Actions in `.github/workflows/ci.yml` are pinned by commit SHA.

## Release and CI/CD (linked repos)

This repo does not hold the release tooling. **Always prefer local CI/CD steps (`rex/pipeline.lua` + `scripts/local-*.sh`) over GitHub Actions whenever possible.**

- CI/CD hub: `/Users/guy/dev/android/cicd` (app alias `randomreminders` in `cicd/apps.json`, GCP project `happypuppy-play-cicd`, service accounts `play-ci-testing` and `play-ci-production`, keyless `gcloud` ADC impersonation). Read before any Play or release work:
  - `cicd/app-state.md`: living source of truth (Play state, packages, keystore locations, track versions).
  - `cicd/AGENTS.md`: workspace rules (clean semver `versionName`, local-first CI/CD policy).
  - `cicd/10-use-case-new-app.md`: first-time Play Console setup for a new app.
  - `cicd/14-local-and-self-hosted-pipelines.md` and `cicd/release-log.md`.
- Sibling apps on the same pipeline:
  - `SimpleDayCounter` (`com.happypuppy.daycounter`, alias `daycounter`) at `/Users/guy/dev/android/SimpleDayCounter`
  - `SpeechTimer_Jetpack` (`com.happypuppy.toastmasterstimer`, alias `speechtimer`) at `/Users/guy/dev/android/SpeechTimer_Jetpack`
  - `MemoryLights` (`com.happypuppy.memorylights`, alias `memorylights`) at `/Users/guy/dev/android/MemoryLights`
  - `MathXRay` (`com.happypuppy.mathx_ray`, alias `mathxray`) at `/Users/guy/dev/android/MathXRay`
- Run local CI/CD from the hub directory:

```bash
cd /Users/guy/dev/android/cicd
scripts/local-ci.sh --app randomreminders
rex do /Users/guy/dev/android/cicd/rex/pipeline.lua app=randomreminders mode=verify
```

- Rules: Uploading to Play, promoting, or changing a rollout is outward-facing — only with the owner's explicit yes. Release from a clean, merged `main` unless the owner says otherwise.

## Known gaps

- **CI/CD pipeline is wired & verified** (local upload keystore `~/.config/android-cicd/keystores/key_randomReminders.p12` + macOS Keychain + git-ignored `keystore.properties` + Dropbox backup + GCP WIF bindings + GitHub secrets/vars + protected `production` Environment + verified signed `1.0.0 (1)` AAB archived at `~/.local/share/android-cicd/artifacts/com.happypuppy.simplerandomreminders/1/app-release.aab`).
- **Planned for later — Google Play Console / Store presence:**
  - Save the upload keystore password from macOS Keychain into LastPass (`Android upload key: Simple Random Reminders`).
  - Create app in Google Play Console (`com.happypuppy.simplerandomreminders`), complete App Content declarations (IARC, Target audience, Data Safety, Privacy Policy URL `https://guyguy2.github.io/SimpleRandomReminders/privacy.html`), prepare Play Store listing copy + feature graphic/icon/screenshots, and upload the archived signed `1.0.0 (1)` AAB manually with Google-generated Play App Signing.
  - Ongoing releases then run directly via `/Users/guy/dev/android/cicd` local GPP/Rex pipeline (`apps.json` alias `randomreminders`).
- Remaining optional P2/P3 engineering backlog and wave history live in [`IMPROVEMENTS.md`](IMPROVEMENTS.md) and [`REMAINING_WORK.md`](REMAINING_WORK.md).
