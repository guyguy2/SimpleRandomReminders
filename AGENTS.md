# AGENTS.md

## Project

Simple Random Reminders (internal name: Yapp; `:app`, package `com.happypuppy.simplerandomreminders`) delivers custom reminder messages at random times within configured windows, frequencies, and active days, with yes/no notification actions, bundled quote packs, JSON/PDF export, and a Glance widget. Stack: Kotlin, Jetpack Compose + Material 3, `core-splashscreen`, Room (v3), **Hilt DI** (NOT Koin), DataStore Preferences, Navigation Compose (`kotlinx.serialization`), Glance, `AlarmManager`. Fully offline - zero internet permission. `minSdk 31`, `compileSdk 37.1`, `targetSdk 36`, JVM 17. Source root: `app/src/main/java/com/happypuppy/simplerandomreminders`.

## Commands

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug                            # local CI gate
./gradlew testDebugUnitTest                                                    # JVM unit tests only
./gradlew assembleRelease                                                      # R8-minified APK
./gradlew lintRelease bundleRelease -PversionCode=N -PversionName=X.Y.Z        # release AAB
```

- **Emulator tests (`app/src/androidTest`):** Run on `Pixel_10` only (`adb -s emulator-5562 ...`), never on a physical phone.

## Architecture & Invariants

- **DI (`di/AppModule.kt`, `di/RepositoryModule.kt`, `YappApplication.kt`):**
  - Uses **Hilt** (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`) - do not introduce Koin.
  - Glance widget bridges Hilt bindings via `@EntryPoint` interface `WidgetEntryPoint` (`widget/WidgetEntryPoint.kt`).
- **ProGuard (`app/proguard-rules.pro`):**
  - Keeps Hilt/Dagger (`dagger.hilt.**`, `javax.inject.**`, `**_HiltModules`, `**_Factory`, `**_MembersInjector`, `hilt_aggregated_deps.**`, `**Hilt_*`, `@Inject`).
  - Keeps Room (`RoomDatabase`, `@Database`/`@Entity`/`@Dao`, `**_Impl`), `kotlinx.serialization` (`Companion`/`serializer(...)`/`**$$serializer`), `YappRoute` + `YappRoute$*`, and enum `values()`/`valueOf(...)` for Room `TypeConverter`s.
- **Room v3 (`data/local/YappDatabase.kt`):** `MIGRATION_1_2` and `MIGRATION_2_3` are registered in `di/AppModule.kt`; exported schemas (`1.json`-`3.json`) under `app/schemas/` must remain committed.
- **Alarms, Receivers & Permissions (`AndroidManifest.xml`, `notification/`):**
  - Manifest declares only `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, and `RECEIVE_BOOT_COMPLETED` (zero internet permission).
  - `ReminderSchedulerImpl` schedules exact alarms via `AlarmManager`. `ReminderAlarmReceiver`, `BootReceiver`, and `NotificationActionReceiver` wrap async work in `goAsync()` with a `SupervisorJob` cancelled inside `finally` so coroutines cannot outlive the `goAsync()` lease.
- **Bundled Quote Packs & DataStore (`data/quotes/`, `data/preferences/`):** `AssetBundledQuotesLoader` loads 7 on-device JSON quote packs from `assets/quote_packs/` (145 quotes), tracked against `quotesPackVersion` in `PreferencesDataSource` / `UserPreferencesDataStore`.
- **Widget, Utilities & UI (`widget/`, `util/`, `ui/`):**
  - Glance widget (`ReminderWidget`, `ReminderWidgetReceiver`, `WidgetEntryPoint`); `PdfExporter`, `JsonBackupManager`, `ReminderBackupExporter`, `EmojiUtils` (`isSingleGrapheme`).
  - `YappNavGraph` (`@Serializable` `YappRoute`: `Home`, `Editor`, `Settings`, `Quotes`), screens, `PresetsBottomSheet`, and `EmojiIconPicker`.
- **Testing & Guards:** JVM tests cover ViewModels, scheduler, quote resolution/loading, emoji validation, notifications, plus UX guards (`ThemeContrastTest`, `TypographyAndSurfaceTest`, `StringAndTokenGuardTest`). Instrumented tests cover Compose ATF (`ScreenAccessibilityTest`).
- **Backlog:** Optional P2/P3 backlog and wave history live in [`IMPROVEMENTS.md`](IMPROVEMENTS.md) and [`REMAINING_WORK.md`](REMAINING_WORK.md).

## Release & Emulator Pointer

- **Alias:** `randomreminders` | **Package:** `com.happypuppy.simplerandomreminders` | **Canonical `Pixel_10` port:** `emulator-5562`
- **Local CI/CD & release:** `cd /Users/guy/dev/android/cicd && rex do rex/pipeline.lua app=randomreminders mode=verify` (or `scripts/local-ci.sh --app randomreminders`)
- **Workspace rules & live Play status:** `/Users/guy/dev/android/cicd/AGENTS.md` and `/Users/guy/dev/android/cicd/app-state.md`

## Agent Execution

- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
