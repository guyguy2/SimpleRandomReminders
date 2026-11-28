# Simple Random Reminders - Remaining Work

## Status by Phase

| Phase | Status |
|-------|--------|
| 1 - Infrastructure | Complete |
| 2 - Domain + Data Layer | Complete |
| 3 - Notification System | Complete |
| 4 - Navigation + Shared Components | Complete |
| 5 - Home Screen | Complete |
| 6 - Editor Screen | Complete |
| 7 - Settings + Quotes | Complete |
| 8 - Widget | Complete |
| 9 - Polish + Wire Up | Complete |

## Functional Gap: Settings Screen Exports (Phase 7) - RESOLVED

~~`PdfExporter` and `JsonBackupManager` utility classes are fully implemented, but `SettingsScreen.kt` never calls them.~~

`SettingsViewModel` now injects `ReminderRepository` and `ApplicationContext`, and exposes `exportPdf(Uri)`, `exportJson(Uri)`, and `importJson(Uri)` methods. One-shot results are emitted via a `SharedFlow<SettingsEvent>` and surfaced as snackbars in `SettingsScreen`. The screen no longer references the repository or Toast directly.

## Minor Omissions (non-blocking)

- `Shape.kt` not created (M3 defaults used - fine)
- `Converters.kt` not created (string encoding used instead - fine)
- `PreferencesRepository` abstraction skipped (DataStore accessed directly - fine)
- `NotificationPermissionHelper` not extracted (logic inline in MainActivity - fine)
- ~~Home screen "Undo" delete is a stub comment~~ (resolved Session 2026-05-16 Wave 2)
- Widget has no tap-to-open-app action

## Session 2026-05-16

- Wired up `SettingsViewModel` exports (PDF, JSON) and JSON import end-to-end. Replaced the in-composable Toast stubs with `SettingsEvent` (sealed interface) -> Snackbar host so errors no longer expose raw exception messages from a Composable scope.
- Baseline build: PASS. Verification build with the change in progress.
- Tests: still none (only Android Studio placeholders).
- Next session resume point: address P0 items from IMPROVEMENTS.md, in priority order:
  1. ~~P0-2: Double-schedule bug in `ReminderEditorViewModel.save()` (line 201-210).~~ Fixed in Wave 2.
  2. ~~P0-3: Broken undo in `HomeScreen` swipe-to-delete.~~ Fixed in Wave 2.
  3. ~~P0-1: `isMinifyEnabled = false` + missing ProGuard rules for Hilt/Room/serialization.~~ Fixed in Wave 3.

## Session 2026-05-16 - Wave 2

- **P0-2 fixed**: `ReminderEditorViewModel.save()` was double-scheduling on edit and scheduling with `id = 0` for new reminders. Restructured into a single save-then-schedule path that persists first, captures the canonical reminder (with assigned id on insert), cancels stale alarms on edit, and only schedules once when `isActive`.
- **P0-3 fixed**: `HomeScreen` swipe-to-delete undo is now wired end-to-end. Added `HomeViewModel.onUndoDeleteReminder(reminder)` which re-inserts the cached snapshot (with a fresh id, preserving message/color/action items/schedule) and re-schedules if it was active. `HomeScreen` snapshots the reminder before calling `onDeleteReminder` and invokes the new undo path when the snackbar action fires. Also added a `hasFiredDelete` guard keyed by `reminder.id` inside `SwipeToDeleteReminderCard` so the `LaunchedEffect` cannot replay a delete if the composable re-enters composition with `EndToStart` already set.
- Verification: `./gradlew assembleDebug testDebugUnitTest` PASS. Tests 1/1 (only the Android Studio placeholder; no new unit tests added this wave).
- Lint: not re-run this wave (no Android resource / manifest changes).
- Next session resume point: P0-1 - enable `isMinifyEnabled = true` in the release build type, add ProGuard rules for Hilt, Room, and kotlinx-serialization. Then move down to P1-1 (N+1 query with `@Relation` + `@Transaction`).

## Session 2026-05-16 - Wave 3

- **P0-1 fixed**: Turned on R8 + resource shrinking for `release` (`isMinifyEnabled = true`, `isShrinkResources = true`) and populated `app/proguard-rules.pro` with keep rules for:
  - **Hilt / Dagger**: keep `@AndroidEntryPoint`, `@HiltAndroidApp`, `@HiltViewModel`, `@Module`, `@InstallIn` classes + members, generated `**_HiltModules`, `**_Factory`, `**_MembersInjector`, `Hilt_*` wrappers, `@Inject` constructors/fields/methods.
  - **Room**: keep `RoomDatabase` subclasses, `@Database/@Entity/@Dao` classes, all `**_Impl` classes (Room codegen), and `@androidx.room.*` annotated members.
  - **kotlinx.serialization**: keep `$Companion.serializer()`, generated `$$serializer` classes, plus an explicit keep on the `YappRoute` sealed hierarchy used by type-safe Compose navigation.
  - Misc: enum `values()/valueOf()` for Room/serialization, source/line info, `*Annotation*`/`Signature`/`InnerClasses` attributes.
- No release signing config exists, so the release build type now falls back to `signingConfigs.getByName("debug")` for local + CI verification. Added a comment marking it must be swapped for a real key before publishing.
- Hit a `lintVitalRelease` false positive: lint flagged `MainActivity` and `ReminderWidgetReceiver` as not "Instantiatable" because it cannot resolve the Hilt-generated parents (`Hilt_MainActivity` etc.) during fatal lint. Both classes do extend `ComponentActivity` / `GlanceAppWidgetReceiver` (which extend `Activity` / `BroadcastReceiver`), so the check is wrong here. Disabled just that single lint id in `app/build.gradle.kts` (`lint { disable += "Instantiatable" }`) with an explanatory comment - did NOT disable lint globally or create a baseline.
- Verification: `./gradlew assembleDebug testDebugUnitTest assembleRelease` all PASS. R8 ran (`app/build/outputs/mapping/release/{mapping,seeds,usage}.txt` produced, Hilt + Room classes kept per `seeds.txt`). Release APK shrunk to ~4.2 MB. Tests still 1/1 (Android Studio placeholder).
- Next session resume point: P1-1 from `IMPROVEMENTS.md` - N+1 query in `ReminderRepositoryImpl` (load reminders + action items via `@Relation` + `@Transaction` instead of per-reminder follow-up queries). After that: P1-2 widget tap-to-open, then start adding real unit tests for ViewModels.

## Session 2026-05-16 - Wave 4

- **P1-1 fixed**: Eliminated the N+1 query in `ReminderRepositoryImpl`. Introduced `ReminderWithActions` POJO (`@Embedded ReminderEntity` + `@Relation` list of `ActionItemEntity`) and added four `@Transaction`-annotated DAO methods on `ReminderDao`: `getAllWithActions` (Flow), `searchWithActions` (Flow), `getActiveWithActions` (suspend list), `getByIdWithActions` (suspend nullable). Inspected generated `ReminderDao_Impl.kt` and confirmed Room now batches the action_items load into a single `WHERE reminderId IN (...)` query, so a reminders read is exactly 2 SQL statements regardless of N. Updated `ReminderRepositoryImpl` to call the new methods plus a new `ReminderWithActions.toDomain()` mapper in `EntityMappers.kt`.
- **Dead code removed**: dropped `ActionItemDao.getByReminderId` (Flow) and `ActionItemDao.getByReminderIdOnce` (suspend) - only the old repo used them. Also dropped the entity-only `ReminderDao.getAll/getActiveReminders/getById/search` since the relation variants supersede them; verified with `rg` that no other code referenced any of them.
- Widget side-effect: `ReminderWidget.provideGlance` was reading `db.reminderDao().getActiveReminders()` directly. Switched to `getActiveWithActions()` and `.reminder.message` so the widget keeps working.
- Schema: no entity columns changed, so no Room migration / version bump required. `@Database(version = 1, exportSchema = false)` unchanged. (Separate `IMPROVEMENTS.md` item about enabling `exportSchema` is still open.)
- Verification: `./gradlew assembleDebug testDebugUnitTest` PASS. `./gradlew assembleRelease` PASS (R8 + Room codegen + Hilt all happy under existing ProGuard rules; release mapping file still produced). Tests still 1/1 (Android Studio placeholder; no new tests added this wave).
- Commit: `0133b31 perf(data): fix N+1 query on reminders via @Relation + @Transaction`.
- Next session resume point: P1-2 widget tap-to-open (wire `actionStartActivity(MainActivity)` on the widget root, deep-link to the tapped reminder later if time). Then start real `HomeViewModel` / `ReminderEditorViewModel` unit tests with a fake `ReminderRepository` + `UnconfinedTestDispatcher`. Optional follow-up: enable Room `exportSchema = true` and check in a baseline schema JSON now that we have new `@Transaction` queries worth protecting.

## Session 2026-05-17 - Wave 5

- **P1-2 fixed**: Widget tap-to-open. `ReminderWidget` root `Column` now carries `.clickable(actionStartActivity<MainActivity>())`, so any tap on the widget surface launches the app. No deep-link / per-reminder route yet — that needs GlanceState carrying the reminder id plus a typed nav arg and is intentionally deferred.
- **First real ViewModel tests landed**: Added `kotlinx-coroutines-test` (1.10.2) + Turbine (1.2.1) to the version catalog + `app` testImplementation. Built shared test infrastructure: `MainDispatcherRule` (JUnit4 TestWatcher that swaps `Dispatchers.Main` for an `UnconfinedTestDispatcher`), `FakeReminderRepository` (in-memory `MutableStateFlow`-backed impl matching Room autoGenerate id behaviour), `FakeReminderScheduler` (records scheduled/cancelled lists).
- `HomeViewModelTest`: 8 cases — default newest-first sort, ALPHABETICAL case-insensitivity, search query filter, `onToggleReminder` cancels alarm when toggled off, `onToggleReminder` schedules alarm when toggled on, `onDeleteReminder` cancels + removes, `onUndoDeleteReminder` re-inserts with fresh id and reschedules when active, `onUndoDeleteReminder` does NOT reschedule when the cached snapshot was inactive.
- `ReminderEditorViewModelTest` intentionally deferred — VM depends on the concrete `UserPreferencesDataStore` (needs Android `Context`) and `ReminderNotificationManager`. Both need interface extraction first (tracked as `IMPROVEMENTS.md` P2-2 and adjacent items). Doing that refactor + tests in a single chunk is out of scope for this session's cap.
- Added `IMPROVEMENTS.md` to the repo: a 13-section P0..P3 audit of architecture, DI, presentation, data, concurrency, error handling, testing, build, performance, security, accessibility, and code-quality findings. Most P0/P1 items it lists are already closed (P0-1 minify, P0-2 double-schedule, P0-3 undo, P1-1 N+1, P1-2 widget tap, P1-3 first ViewModel tests). Remaining P1 items: P1-4 structured `BroadcastReceiver` scopes, P1-5 backup/data-extraction rules, P1-6 (closed wave 1), P1-7 Room `exportSchema = true`.
- Also added `.claude/` to `.gitignore` so per-project Claude Code skill caches don't get committed.
- Verification: `./gradlew assembleDebug testDebugUnitTest` PASS. Tests 9/9 (1 placeholder + 8 new `HomeViewModelTest`). `./gradlew assembleRelease` not re-run this wave (no build-config / proguard / dep-runtime changes).
- Next session resume point: extract `UserPreferencesDataStore` -> `PreferencesDataSource` interface (P2-2) so `ReminderEditorViewModel` can be unit-tested with a fake. Then add `ReminderEditorViewModelTest` covering the wave-2 double-schedule regression, validation errors, and load-existing vs. load-defaults paths. After that: P1-4 structured BroadcastReceiver coroutine scopes (`ReminderAlarmReceiver`, `BootReceiver`, `NotificationActionReceiver`).

## Session 2026-05-17 - Wave 7

- **P2-2 partial**: Extracted `PreferencesDataSource` interface in front of `UserPreferencesDataStore` and a sibling `NotificationPreviewer` interface in front of `ReminderNotificationManager.showPreviewNotification(...)`. Concretes are unchanged in behaviour - `UserPreferencesDataStore` now implements `PreferencesDataSource`; `ReminderNotificationManager` implements `NotificationPreviewer`. Both bound in `RepositoryModule` via `@Binds`. All consumers (`MainActivity`, `ReminderEditorViewModel`, `QuotesViewModel`, `SettingsViewModel`) now depend on the interfaces, not the concretes. This unblocks ViewModel unit testing on the JVM since neither DataStore (Android `Context`) nor `NotificationManager` need to be stood up.
- **`ReminderEditorViewModelTest` added**: 11 cases via `FakePreferencesDataSource` + `FakeNotificationPreviewer` (new) plus the existing `FakeReminderRepository` / `FakeReminderScheduler`. Coverage:
  - `loadReminder(-1L)` seeds state from preferences defaults (custom `defaultActiveDays="1,3,5"` parses to `{MON,WED,FRI}`).
  - `loadReminder(existingId)` populates state from repo, sets `isEditing = true`.
  - `loadReminder` is idempotent once `isLoaded` - user edits survive a re-entry call.
  - `save()` blank message -> `validationError = "Reminder message cannot be empty"`, no persist / schedule.
  - `save()` end <= start -> `validationError = "End time must be after start time"`, no schedule.
  - `onMessageChanged` clears the `validationError`.
  - Insert path: persists once, scheduled exactly once, scheduled reminder carries the assigned id (not 0). (Wave-2 regression guard.)
  - Update path: persists, cancels old alarm, schedules exactly once with the same id. (Wave-2 double-schedule regression guard - this is the case the wave-2 fix in `ReminderEditorViewModel.save()` was about.)
  - Edit-when-inactive: cancels but never schedules.
  - `save()` filters out blank action items.
  - `previewNotification()` forwards current message + sound URI to the previewer.
- Verification: `./gradlew assembleDebug testDebugUnitTest --no-daemon` PASS. Tests 20/20 (was 9/9 - 11 new cases in `ReminderEditorViewModelTest`).
- Commits: `3aca128 refactor(data,notification): extract preferences + preview interfaces (P2-2)`, `a6b369f test(editor): add ReminderEditorViewModel unit tests with fakes`.
- Next session resume point: P1-4 structured `BroadcastReceiver` scopes (`ReminderAlarmReceiver`, `BootReceiver`, `NotificationActionReceiver` - replace `CoroutineScope(Dispatchers.IO).launch` + `goAsync()` patterns with `goAsync()` + a `CoroutineScope` whose `Job` is cancelled inside `finish()`). After that: `SettingsViewModelTest` (export/import success + error event paths using the existing fake repo + a fake exporter seam), then `QuotesViewModelTest`.

## Session 2026-05-19 - Wave 8

- **P1-4 structured BroadcastReceiver scopes** closed across all three receivers. Replaced the bare `CoroutineScope(Dispatchers.IO).launch { ... }` after `goAsync()` with a structured scope: `val pendingResult = goAsync(); val job = SupervisorJob(); val scope = CoroutineScope(Dispatchers.IO + job); scope.launch { try { ... } finally { pendingResult.finish(); job.cancel() } }`. Applied to `BootReceiver`, `NotificationActionReceiver`, and `ReminderAlarmReceiver`. The `SupervisorJob` is cancelled in the same `finally` that releases `pendingResult`, so the receiver's coroutine cannot outlive the `goAsync()` lease and any child launched in the future is cleaned up deterministically. Behaviour is otherwise identical (single top-level coroutine per `onReceive`; no children today).
- Verification: `./gradlew assembleDebug` PASS (56s). `./gradlew testDebugUnitTest` PASS, 20/20 unchanged (1 placeholder + 11 `ReminderEditorViewModelTest` + 8 `HomeViewModelTest`). No new tests this wave - the change is pure lifecycle wiring of an existing `goAsync()` path. `./gradlew assembleRelease` not re-run (no build-config / proguard / dep-runtime changes).
- IMPROVEMENTS.md P1-4 is now closed. Remaining P1 items: P1-5 backup/data-extraction rules, P1-7 Room `exportSchema = true`. The deeper IMPROVEMENTS.md observation about adding a per-call timeout around `reminderRepository.getReminderById(...)` in `ReminderAlarmReceiver` (DB-lock hang risk) is *not* addressed here - flagged as a follow-up since it is a separate behavioural change.
- Next session resume point: `SettingsViewModelTest` (export/import success + error event paths using the existing `FakeReminderRepository` + a fake exporter seam), then `QuotesViewModelTest`. After tests: P1-5 backup/data-extraction rules and P1-7 Room `exportSchema = true` (small, mechanical).

## Session 2026-07-10 - Wave 8b (secondary)

- P1-4 already landed (`571a8c3`); this session added the deferred ViewModel tests.
- **Seams for testability** (Wave-7 pattern):
  - `ReminderBackupExporter` + `DefaultReminderBackupExporter` wraps `PdfExporter` / `JsonBackupManager`. Destinations are URI *strings* so JVM tests avoid android.jar `Uri` stubs (`Uri.EMPTY` is null there). Bound in `RepositoryModule`. `SettingsViewModel` no longer depends on `@ApplicationContext`.
  - `BundledQuotesLoader` + `RawResourceBundledQuotesLoader` loads `res/raw/quotes`. `QuotesViewModel` no longer depends on `@ApplicationContext`.
- **`SettingsViewModelTest`** (9): preference write-through (frequency, dark mode, StateFlow seed), PDF/JSON export success + error events, JSON import success (inserts with fresh ids) + error (no insert). Fakes: `FakeReminderBackupExporter`, existing `FakeReminderRepository` / `FakePreferencesDataSource`.
- **`QuotesViewModelTest`** (7): unfiltered list + categories, category filter, clear category, search precedence over category, clear search restores category, seed-when-unseeded, skip-seed-when-already-seeded. Fakes: `FakeQuoteRepository`, `FakeBundledQuotesLoader`.
- Verification: `./gradlew assembleDebug testDebugUnitTest` PASS. Tests 36/36 (1 placeholder + 8 Home + 11 Editor + 9 Settings + 7 Quotes).
- Next session resume point: P1-5 backup/data-extraction rules, P1-7 Room `exportSchema = true`.

## Session 2026-07-10 - Wave 9

- **P1-5 closed**: Configured Auto Backup / data extraction exclusions so sensitive data is not cloud-backed by default.
  - `backup_rules.xml` (fullBackupContent path) and `data_extraction_rules.xml` (API 31+ cloud-backup + device-transfer) exclude:
    - Room DB `yapp_database` (+ `-shm` / `-wal` / `-journal`)
    - DataStore prefs directory `datastore/` under the files domain
  - Manifest still has `allowBackup="true"`; non-sensitive paths may still backup. Intentional portability remains Settings JSON export/import.
- **P1-7 closed**: Room `exportSchema = true` on `YappDatabase`; `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts`. Committed baseline `app/schemas/com.happypuppy.simplerandomreminders.data.local.YappDatabase/1.json` (v1, identityHash `ccacd6effd92a6c1d533e5f652cdc48e`).
- Verification: `./gradlew assembleDebug testDebugUnitTest --no-daemon` PASS (tests unchanged 36/36).
- All IMPROVEMENTS.md P1 items closed except any historical P1-6 (export stubs - already fixed earlier waves) and remaining open work is P2+.
- Next session resume point: P1-2 residual (widget still builds its own Room DB via `Room.databaseBuilder` - use Hilt EntryPoint), or P2 items (domain-free `ReminderColor`, nav events Channel, strings.xml extraction).

## Session 2026-07-10 - Wave 10

- **P1-2 residual closed**: `ReminderWidget` no longer opens Room via bare `Room.databaseBuilder` / `db.close()` on every update.
  - Added `WidgetEntryPoint` (`@EntryPoint` / `@InstallIn(SingletonComponent)`) exposing `reminderRepository(): ReminderRepository`.
  - `provideGlance` resolves deps with `EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)` and calls `getActiveReminders()` on the app singleton graph (same DB as the rest of the app).
  - UI behaviour unchanged: random active message, "No active reminders" empty state, "Tap to open" on failure, tap launches `MainActivity`.
- Verification: `./gradlew assembleDebug testDebugUnitTest --no-daemon` PASS. Tests **36/36** unchanged.
- Next session resume point: P2-1 domain-free `ReminderColor` (no Compose `Color` in domain - map in UI layer), or P2-3 nav one-shot events via `Channel`, or strings.xml extraction.

## Session 2026-07-10 - Wave 11

- **P2-1 closed:** Domain-free `ReminderColor` - no Compose types in domain.
  - `domain/model/ReminderColor.kt` keeps only `hex` + `label` (plus `fromHex`).
  - UI mapping: `val ReminderColor.color: Color` in `ui/theme/ReminderColorExt.kt` (maps to existing `ReminderTeal` etc.).
  - Call sites: `ColorPickerRow`, `ReminderCard` import the extension. Data/util (`EntityMappers`, JSON backup, PDF) already used `.hex` only - unchanged.
- Verification: `./gradlew assembleDebug testDebugUnitTest --no-daemon` PASS. Tests **36/36** unchanged.
- Next session resume point: P2-3 nav one-shot events via `Channel`, or P2-5 strings.xml extraction.

## Session 2026-09-12 - Wave 12

- Baseline: `assembleDebug testDebugUnitTest` PASS, 36/36 tests.
- Environment note: the JDK 17 dir under `~/.gradle/jdks/eclipse_adoptium-17-aarch64-os_x.2/` is a wrapper folder; the real home is `.../jdk-17.0.19+10/Contents/Home` (must be used as `JAVA_HOME`).
- **P2-3 closed** (`2072cff`): `ReminderEditorViewModel.save()` emits `EditorEvent.Saved` via a buffered `Channel` (`events`); screen collects in `LaunchedEffect(viewModel)`. Tests assert on the channel with Turbine.
- **P2-9 closed** (`37bc21d`): `IntentCompat.getParcelableExtra` for the ringtone picker result.
- **MainActivity lifecycleScope** (`04c5ecf`): `verifyScheduling()` uses `lifecycleScope.launch(Dispatchers.IO)`.
- **P3-6 closed** (`ec3e6d2`): DAO providers `@Singleton`.
- **P2-11 / P2-12 closed** (`5d0ead9`): switch contentDescription via `a11y_enable_reminder` / `a11y_disable_reminder` strings; color swatches `selectable(role = RadioButton)` + label.
- **RandomTimeGeneratorTest** (`6db3331`): 8 tests (P1-3 residual).
- **P2-8 closed** (`9ff7249`): `DarkModePreference` moved to `domain/model`.
- **P2-4 closed** (`9d092d6`): `searchExpanded` uses `rememberSaveable`.
- Verification: `assembleDebug testDebugUnitTest` PASS. Tests **44/44** (1 placeholder + 8 Home + 11 Editor + 9 Settings + 7 Quotes + 8 RandomTimeGenerator).
- New issues logged in IMPROVEMENTS.md as W12-1..W12-6 (alarm reshuffle on every launch, editor save failure path, search collapse keeps query, duplicate fallback minutes, receiver timeout, annotation-target warning).

## Session 2026-11-28 - Waves 13 & 14 (Standardization, UX/ATF, Reliability & Privacy Policy)

- **Wave 13 (`2903a3a`):** Standardized repo to HappyPuppyApps workspace conventions (`AGENTS.md` + `CLAUDE.md -> AGENTS.md`, MIT `LICENSE`, hardened `.gitignore`, SHA-pinned `.github/workflows/ci.yml` + `dependabot.yml`, shared skills symlinks, `cicd/apps.json` alias `randomreminders` on port `5562`), upgraded toolchain (`compileSdk 37.1`, `targetSdk 36` Variant API gate, AGP `9.5.3`, Kotlin `2.4.21`, KSP `2.3.14`, Compose BOM `2026.11.01`, Room `2.8.5`, Hilt `2.60.1`, DataStore `1.3.0`, Glance `1.2.0`, Nav `2.10.2`, GPP `4.1.2`), completed M3 UX/WCAG/ATF pass (`P2-5` strings externalization + `StringAndTokenGuardTest`, `P2-6` `TimeFormatters.kt`, `P2-10` in-app `ExactAlarmBanner` rationale, `W12-3` clear search on collapse, `Shape.kt`, `values-night` splash background, `ThemeContrastTest`, `TypographyAndSurfaceTest`, `ScreenAccessibilityTest`).
- **Wave 14:**
  - **W12-1 closed:** Made `ReminderSchedulerImpl.scheduleReminder()` idempotent (cancels today's slots first via `AlarmBackend` seam) and added `ensureRemindersScheduled()` so `MainActivity` launch/rotation does not reshuffle already-scheduled reminders; `HomeViewModel.onExactAlarmPermissionGranted()` arms schedules immediately when permission is granted. Added 5 unit tests in `ReminderSchedulerImplTest`.
  - **W12-2 closed:** Guarded `ReminderEditorViewModel.save()` against double-tap + wrapped persistence/scheduling in `try / catch(CancellationException) / catch / finally` emitting `EditorEvent.SaveFailed` and resetting `isSaving = false`; wired snackbar + `Reject` haptic in `ReminderEditorScreen`; added insert/update failure unit tests.
  - **W12-4 closed:** Deduplicated `RandomTimeGenerator` small-window fallback (`findNearestUnusedMinute`) and added distinctness tests across seeds.
  - **W12-5 closed:** Added `withTimeoutOrNull(8_000L)` guards to `ReminderAlarmReceiver`, `BootReceiver`, and `NotificationActionReceiver`.
  - **W12-6 closed:** Added `@param:ApplicationContext` to `UserPreferencesDataStore` and `BundledQuotesLoader`; removed unused import in `HomeViewModel`.
  - **Gradle `9.9.3`:** Upgraded wrapper with pinned SHA-256 (clears `AndroidGradlePluginVersion` lint warning).
  - **Privacy Policy & Screenshots:** Added `docs/privacy.html` (GitHub Pages), wired accessible Privacy Policy row in `SettingsScreen` About card with `ActivityNotFoundException` fallback, and refreshed `screenshots/{home,editor,quotes,settings}.png` on `Pixel_10`.
- **Verification:** `62/62` JVM unit tests PASS, `lintDebug` & `lintRelease` 0 errors, `5/5` `Pixel_10` (`emulator-5562`) instrumented/ATF tests PASS, R8-minified 16 KB aligned release APK (`4.2 MB`) smoke-tested on `Pixel_10` with zero crashes.

## Session 2026-11-28 - Wave 15 (Emoji Icons, 7 Bundled JSON Quote Packs & Presets Polish)

- **Optional Emoji Icons (Room v2 → v3):**
  - Added nullable `iconEmoji: String? = null` to `Reminder`, `ReminderEntity`, `EntityMappers`, `ReminderBackup` (`JsonBackupManager`, validated with `isSingleGrapheme` on import), `ReminderPreset` (fitting emojis across all 10 presets), and Room `YappDatabase` v3 with explicit `MIGRATION_2_3` + committed `app/schemas/.../3.json`.
  - Built accessible `EmojiIconPicker` (`ui/screen/editor/components/EmojiIconPicker.kt`) with live tinted `ReminderIconBadge` preview, single-grapheme `OutlinedTextField` + Clear button, and 12 curated `>= 48.dp` 1-tap emoji chips (all strings in `res/values/strings.xml`, `defaultMinSize` safe for `2.0x` font scale).
  - Rendered tinted `ReminderIconBadge` on `ReminderCard` and `PresetsBottomSheet` (with high-contrast `onSurface`/`onSurfaceVariant` fallback `AutoAwesome`/`Notifications` icon when unset) and prepended `iconEmoji` to notification titles in `ReminderNotificationManager` (`formatNotificationTitle`).
- **7 Bundled On-Device JSON Quote Packs (`assets/quote_packs/*.json`, 145 quotes):**
  - Replaced legacy `res/raw/quotes.json` with `AssetBundledQuotesLoader` + pure `QuotePackParser` (off-main-thread `Dispatchers.IO` + `Mutex` cache) exposing `QuotePack` metadata and 145 flattened quotes across 7 packs (`motivation`, `positivity`, `mindfulness`, `health`, `gratitude`, `stoic`, `habits`).
  - Added versioned quote-pack seeding (`quotesPackVersion` in DataStore + atomic `@Transaction QuoteDao.replaceAll` / `QuoteRepository.replaceQuotes`) so existing installs automatically refresh from v1 to all 7 packs.
  - Expanded `QuotePoolCategory` to all 8 pools, updated `Positive Message` starter to rotate from `positivity`, added `Stoic Wisdom` and `Habits & Focus` presets (10 presets total), and added a 1-tap `"Use pack as rotating reminder"` banner CTA in `QuotesScreen`.
- **Material 3 deprecation fix:** Replaced deprecated `rememberModalBottomSheetState` in `PresetsBottomSheet.kt` with `rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))` (zero compiler warnings).
- **Verification:** `86/86` JVM unit tests PASS (including `EmojiUtilsTest`, `BundledQuotesLoaderTest`, `ReminderNotificationManagerTest`, expanded `ReminderPresetsTest`, `QuoteMessageResolverTest`, `QuotesViewModelTest`, `ReminderEditorViewModelTest`), `lintDebug` & `lintRelease` 0 errors, `7/7` `Pixel_10` (`emulator-5562`) Compose ATF/instrumented tests PASS, R8-minified release APK (`4.4 MB`) cold-launch smoke-tested on `Pixel_10` with zero crashes, and refreshed `screenshots/{home,editor,quotes,settings}.png`.

## Next Phase (Planned for Later)

- **CI/CD pipeline (DONE 2026-11-28):** Upload keystore `~/.config/android-cicd/keystores/key_randomReminders.p12` (PKCS12, RSA 4096, alias `upload`, cert SHA-256 `D5:B1:06:A3:EB:44:36:18:B1:2D:3C:68:50:F9:DF:21:A9:A7:E6:35:DD:A5:2B:2A:6E:BE:90:E1:E8:6B:56:46`), macOS Keychain, git-ignored `keystore.properties`, Dropbox backup, GitHub secrets/vars + protected `production` Environment + GCP WIF IAM bindings, and verified signed `1.0.0 (1)` AAB (`gplay preflight` 0 errors, 4/4 16 KB `.so` aligned, archived at `~/.local/share/android-cicd/artifacts/com.happypuppy.simplerandomreminders/1/app-release.aab`).
- **Google Play Console / Store presence (remaining for later):**
  1. Save the upload keystore password from macOS Keychain into LastPass (`Android upload key: Simple Random Reminders`).
  2. Create app in Google Play Console (`com.happypuppy.simplerandomreminders`), complete App Content declarations (Privacy Policy URL `https://guyguy2.github.io/SimpleRandomReminders/privacy.html`, IARC, Target audience, Data Safety), prepare Play Store listing copy + feature graphic/icon/screenshots, and upload the archived `1.0.0 (1)` AAB manually with Google-generated Play App Signing.
  3. Ongoing releases then run directly via `/Users/guy/dev/android/cicd` local GPP/Rex pipeline (`apps.json` alias `randomreminders`).
