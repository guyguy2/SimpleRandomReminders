# IMPROVEMENTS.md

## 1. Project Overview

Simple Random Reminders (internal codename: Yapp) is an Android app that delivers random push notifications at user-configured times throughout the day. Users create reminders with a message, color label, daily frequency (1-9x), a time window, active days of the week, optional action items (yes/no questions shown as notification buttons), and a custom notification sound. A secondary feature surfaces a bundled motivational quotes library with category filtering and the ability to promote a quote into a reminder. The app also provides a Glance-based home screen widget that shows a random active reminder. The tech stack is: Kotlin + Jetpack Compose + Material 3, Room (KSP), Hilt, DataStore Preferences, Navigation Compose (type-safe), AlarmManager for exact-alarm scheduling, and Glance for the widget. The project is a single-module Android app with package-level layering: `data`, `domain`, `di`, `ui`, `notification`, `widget`, and `util`.

---

## 2. Architecture & Module Structure

**Overall assessment:** The layering intent is sound - domain models are kept clean and the repository pattern is applied consistently. However several structural issues exist.

### Issues

**KMP not applicable.** This is a plain Android module. No multi-module Gradle setup exists.

~~**Domain layer leaks UI/Android types.**~~ **DONE Wave 11 (P2-1).**
`ReminderColor` is now platform-free (`hex` + `label` only). Compose mapping is `ReminderColor.color` extension in `ui/theme/ReminderColorExt.kt`.

**`ReminderSchedulerImpl` lives in `domain/scheduler/`** but it depends on `android.app.AlarmManager`, `android.content.Context`, and `notification.ReminderAlarmReceiver`. The interface belongs in `domain`; the implementation should live in `data` or `notification` to keep `domain` platform-free.

~~**`UserPreferencesDataStore` is a concrete class referenced directly by three ViewModels.**~~ **DONE Wave 7 (P2-2).** `PreferencesDataSource` interface + `FakePreferencesDataSource` in tests.

**No convention plugins.** With a single module this is low priority, but the build file duplicates settings that would normally live in a shared plugin. Worth noting if the project ever grows.

~~**`exportSchema = false` in `YappDatabase`.**~~ **DONE Wave 9 (P1-7).** `exportSchema = true` with `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`; baseline snapshot committed at `app/schemas/.../YappDatabase/1.json`.

---

## 3. Dependency Injection

**Overall assessment:** Hilt is set up correctly. `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `@Binds`/`@Provides` split across `AppModule` and `RepositoryModule` is the right pattern.

### Issues

~~**DAO singletons are missing `@Singleton`.**~~ **DONE Wave 12 (P3-6, `ec3e6d2`).** All three DAO providers in `AppModule.kt` are `@Singleton`.

**`NotificationActionReceiver` injects `ActionItemDao` directly.** This bypasses the repository layer and couples the receiver to the data layer. Inject `ReminderRepository` (or a dedicated use-case) instead so business logic and data access rules remain centralised.

~~**`MainActivity` uses a bare `CoroutineScope(Dispatchers.IO)` for `verifyScheduling()`.**~~ **DONE Wave 12 (`04c5ecf`).** Now `lifecycleScope.launch(Dispatchers.IO)`.

**`verifyScheduling()` re-randomizes today's alarms on every `MainActivity.onCreate`, including rotation.** (Found Wave 12.) `rescheduleAllReminders()` -> `scheduleReminder()` generates a fresh random set each call and only `setExact`s the times still in the future. It never cancels the previous set first, so indices whose new time is already past keep their *old* alarm while other indices are overwritten. After several app launches in a day a reminder can have more than `frequencyPerDay` pending alarms. Fix options: make `scheduleReminder` idempotent (call `cancelReminder` first), or persist today's generated schedule and only (re)schedule when it is missing. Product decision: should opening the app reshuffle today's times at all?

~~**`UserPreferencesDataStore` has no interface.**~~ **DONE Wave 7 (P2-2).**

---

## 4. Presentation Layer (Compose + ViewModels)

**Overall assessment:** The MVVM intent is clear, `StateFlow` + `collectAsStateWithLifecycle` is used throughout, and state is held in data classes. Several correctness and recomposition issues exist.

### Issues

**Broken undo after swipe-to-delete.** `HomeScreen.kt:148-152` shows a snackbar with an "Undo" action but does nothing when tapped - the deletion is not reversible:
```kotlin
if (result == SnackbarResult.ActionPerformed) {
    // Re-create the reminder (simplified undo)
    // In a real app, you'd want to restore from a cached copy
}
```
The `onDelete` callback is fired before the snackbar resolves, so the reminder is already gone. Fix: cache the reminder in the composable before firing `onDelete`, then re-insert it on undo, or (better) move the optimistic delete + undo logic into the ViewModel using a pending-deletion state.

**`SwipeToDeleteReminderCard` re-creates `dismissState` on every recomposition.** `rememberSwipeToDismissBoxState()` at `HomeScreen.kt:170` has no key so it resets whenever the list item recomposes. Because the list uses `key = { it.id }` this is mostly safe, but the `LaunchedEffect(dismissState.currentValue)` at line 172 will fire every time the composable re-enters composition with `EndToStart` already set, triggering double-deletes. Reset the state after triggering the delete:
```kotlin
LaunchedEffect(dismissState.currentValue) {
    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
        onDelete()
        dismissState.reset()
    }
}
```

~~**`save()` callback in `ReminderEditorViewModel` takes a lambda (`onSuccess: () -> Unit`).**~~ **DONE Wave 12 (P2-3, `2072cff`).** `save()` emits `EditorEvent.Saved` on a buffered `Channel` exposed as `events`; `ReminderEditorScreen` collects it in `LaunchedEffect(viewModel)` and pops back.

**`ReminderEditorViewModel.save()` has no failure path.** (Found Wave 12.) If `insertReminder`/`updateReminder` throws, the coroutine dies inside `viewModelScope`, `isSaving` stays `true` forever and no event or error reaches the screen. Wrap in `runCatching` and emit an `EditorEvent.Error` (see how `SettingsViewModel` does it).

**`ReminderEditorViewModel.save()` calls `reminderScheduler.scheduleReminder(reminder)` unconditionally after the conditional `cancelReminder` + `scheduleReminder` block.** `ReminderEditorViewModel.kt:201-210`:
```kotlin
if (state.isEditing) {
    reminderRepository.updateReminder(reminder)
    reminderScheduler.cancelReminder(reminder)
} else {
    val id = reminderRepository.insertReminder(reminder)
    reminderScheduler.scheduleReminder(reminder.copy(id = id))
}

if (reminder.isActive) {
    reminderScheduler.scheduleReminder(reminder)  // BUG: double-schedules on edit
}
```
When editing an active reminder, `scheduleReminder` is called twice (once at line 210 via the second `if`, and once at line 206 inside the `else` for a new reminder). The editing path at line 204 cancels, but then line 210 re-schedules using `reminder` (which has `id = 0` for a new reminder). This should be restructured into a single conditional.

**`SettingsScreen` accesses `ReminderRepository` directly through a TODO comment.** `SettingsScreen.kt:59`: the PDF export launcher is a no-op stub. The `SettingsViewModel` should own backup/export and inject the repository. The screen's current comment "injected via ViewModel would be cleaner, but works for now" acknowledges this - it should be fixed.

~~**`searchExpanded` UI state is held in the composable (`HomeScreen.kt:67`, `QuotesScreen.kt:50`).**~~ **DONE Wave 12 (P2-4, `9d092d6`)** via `rememberSaveable` (survives rotation and process death; kept out of the ViewModel because it is pure view chrome).

**Collapsing the search bar does not clear the query.** (Found Wave 12.) In both `HomeScreen` and `QuotesScreen`, toggling search off hides the `SearchBar` while `uiState.searchQuery` keeps filtering the list with no visible indicator. Either clear the query on collapse or keep the bar visible while a query is non-blank. Product decision.

**`QuotesScreen` inlines the category chip list directly in the composable.** This is a small duplication with the category-chip pattern in `SortChipRow`. No blocking issue, but a shared `ChipRow` composable would reduce duplication.

**`ReminderColor` is used in `HomeViewModel.kt:56` for sort-by-color** by iterating `ReminderColor.entries.indexOf(it.color)`. This works but is O(n) per item per sort. Given the small list size this is not a performance problem, but it is fragile - if two enum entries ever shared a color the sort would be non-deterministic.

---

## 5. Data Layer

**Overall assessment:** Repository interfaces, implementations, and mappers are clean and focused. The N+1 query pattern is the most significant correctness issue.

### Issues

**N+1 query pattern in `ReminderRepositoryImpl`.** Every call to `getAllReminders()`, `searchReminders()`, and `getActiveReminders()` issues one SQL query per reminder to fetch action items (`actionItemDao.getByReminderIdOnce`). With many reminders this will be slow and will cause excessive database transactions.

Fix: Use Room's `@Relation` with `@Transaction` to fetch reminders and their action items in two queries total:
```kotlin
// New data class in the data layer
data class ReminderWithActions(
    @Embedded val reminder: ReminderEntity,
    @Relation(parentColumn = "id", entityColumn = "reminderId")
    val actionItems: List<ActionItemEntity>
)

// In ReminderDao
@Transaction
@Query("SELECT * FROM reminders ORDER BY createdAt DESC")
fun getAllWithActions(): Flow<List<ReminderWithActions>>
```
This eliminates the N+1 and the `getByReminderIdOnce` DAO method becomes unused.

**`updateReminder` does a delete-all + re-insert for action items.** `ReminderRepositoryImpl.kt:58-62`. While this is simple, it discards action item IDs and completion state on every edit. If action item history (e.g., `isCompleted`, `completedAt`) is important to preserve, use an upsert strategy instead.

**`activeDays` is stored as a comma-separated string.** This is functional but fragile. A type converter for `Set<DayOfWeek>` is slightly more robust and removes the parse-at-read cost that appears in three places: `EntityMappers.kt:17-20`, `ReminderEditorViewModel.kt:78-82`, and `UserPreferencesDataStore.kt:47`. Consider a Room `@TypeConverter`.

**`UserPreferences.defaultActiveDays` is a raw `String` field.** The same CSV parsing logic is duplicated in `ReminderEditorViewModel.kt:78-82` and `UserPreferencesDataStore.kt:47`. Centralise parsing into an extension function or a value class.

**No database migration strategy.** `YappDatabase` is at version 1 with `exportSchema = false`. The first time a schema change is needed there will be no baseline to migrate from. Enable schema export now (see Architecture section).

**`ReminderDao.insert` uses `OnConflictStrategy.REPLACE`.** If a reminder is inserted with a non-zero ID that already exists, it will silently overwrite the existing record. The safer strategy for inserts is `OnConflictStrategy.ABORT`.

---

## 6. Concurrency & Coroutines

**Overall assessment:** `viewModelScope` is used correctly in ViewModels. `stateIn` with `WhileSubscribed(5000)` is the right idiom. Two patterns need fixing.

### Issues

**Bare `CoroutineScope(Dispatchers.IO)` in three BroadcastReceivers.** `ReminderAlarmReceiver.kt:23`, `BootReceiver.kt:21`, and `NotificationActionReceiver.kt` each create an unstructured coroutine scope. If the process is killed while the coroutine is running, `pendingResult.finish()` may never be called and Android will ANR the broadcast receiver. Using `goAsync()` with a `ProcessLifecycleOwner`-scoped coroutine, or WorkManager for boot tasks, would be more robust. At minimum the scope should be a module-level `CoroutineScope(SupervisorJob() + Dispatchers.IO)` that is cancelled at an appropriate lifecycle point.

**`ReminderAlarmReceiver` reads the repository on `Dispatchers.IO` without a timeout.** (Still open after Wave 12; `withTimeoutOrNull(10_000)` around the read is the minimal fix.) If the database is locked or corrupted the receiver will hang indefinitely. Add a timeout:
```kotlin
withTimeout(10_000) {
    val reminder = reminderRepository.getReminderById(reminderId)
    // ...
}
```

**`QuotesViewModel.seedQuotesIfNeeded()` calls `preferencesDataStore.preferences.first()` inside `init`.** This suspends once on the first collection. It is safe but could race with the first UI subscription. It would be cleaner to check the seeded flag as part of the existing `uiState` flow derivation rather than in `init`.

~~**`ReminderWidget.provideGlance` creates and closes a `Room` database instance on every widget update.**~~ **DONE Wave 10 (P1-2 residual).** Widget resolves `ReminderRepository` via Hilt `WidgetEntryPoint` + `EntryPointAccessors.fromApplication`, reusing the app singleton DB (no bare `Room.databaseBuilder` / `db.close()`).

---

## 7. Error Handling

**Overall assessment:** The codebase largely ignores errors. No `Result` wrapper, no typed error domain, and most failures are silently swallowed or produce `Toast` messages.

### Issues

**Repository methods have no error type.** Every `suspend fun` in `ReminderRepository` and `QuoteRepository` either returns a value or throws an uncaught exception. A `sealed class` result type or Kotlin's `Result<T>` would allow ViewModels to present meaningful error states:
```kotlin
// Example
sealed class ReminderError {
    data object NotFound : ReminderError()
    data class DatabaseError(val cause: Throwable) : ReminderError()
}
```

**`SettingsScreen.kt` imports from backup/PDF with bare try/catch + Toast.** `SettingsScreen.kt:57-90`. Errors are reported as `Toast.makeText(..., e.message, ...)`. User-visible error messages should not expose raw exception messages. Route errors through the ViewModel so they can be shown in a Snackbar with a localized message.

**`JsonBackupManager.importFromJson` returns `emptyList()` on null stream** (`JsonBackupManager.kt:74-76`) with no indication to the caller that the import failed vs. imported zero reminders. The return type should be `Result<List<Reminder>>`.

**`ReminderWidget` silently catches all exceptions and shows "Tap to open"** (`ReminderWidget.kt:39`). Catching `Exception` broadly hides bugs. At minimum log the exception.

**Validation error in `EditorUiState` is a raw `String?`** (`EditorUiState.kt:33`). This means validation messages are hardcoded English strings in the ViewModel rather than string resource IDs, making them untranslatable. Use a sealed class with string resource references.

---

## 8. Testing

**Overall assessment:** The project has essentially no tests. Both test files (`ExampleUnitTest.kt` and `ExampleInstrumentedTest.kt`) are the unchanged Android Studio placeholder tests.

### Issues

**Zero meaningful test coverage.** Key business logic that should be covered:

- ~~`RandomTimeGenerator.generate()`~~ **DONE Wave 12 (`6db3331`)** - `RandomTimeGeneratorTest` (8 tests): count, window bounds, sorting, spacing, determinism, small-window fallback.
- `ReminderSchedulerImpl.generateRequestCode()` - verify no collisions for reasonable reminder ID + dayOfYear + index combinations.
- ~~`HomeViewModel`~~ **DONE Wave 5** (`HomeViewModelTest`, 8).
- ~~`ReminderEditorViewModel`~~ **DONE Wave 7** (`ReminderEditorViewModelTest`, 11; Wave 12 asserts on the `events` channel).
- `EntityMappers` - round-trip tests for `toDomain` / `toEntity`.
- `JsonBackupManager` - serialization round-trip test.

~~**No testing dependencies for ViewModel unit tests.**~~ **DONE Wave 5** (`kotlinx-coroutines-test`, `turbine`). Original note kept for reference:
```toml
[versions]
coroutinesTest = "1.10.2"
turbine = "1.1.0"
mockk = "1.13.12"

[libraries]
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutinesTest" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }
mockk = { group = "io.mockk", name = "mockk", version.ref = "mockk" }
```

**No Room in-memory test database.** There are no DAO tests. Adding `@RunWith(AndroidJUnit4::class)` DAO tests with an in-memory Room database would cover the N+1 fix and migration correctness.

**`@OptIn(ExperimentalCoroutinesApi::class)` is required but no `TestCoroutineScheduler`/`UnconfinedTestDispatcher` setup exists.** Any future ViewModel tests will need `@get:Rule val mainDispatcherRule = MainDispatcherRule()`.

---

## 9. Build & Gradle

**Overall assessment:** The version catalog is used correctly. AGP, Kotlin, and Compose BOM versions are forward-looking. A few correctness and hygiene items remain.

### Issues

**`isMinifyEnabled = false` in the release build type.** `app/build.gradle.kts:29`. Shipping a release APK without minification means dead code (including all of Hilt's generated code) is included. Enable minification and add the necessary ProGuard rules for Hilt, Room, and kotlinx-serialization:
```kotlin
release {
    isMinifyEnabled = true
    proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
    )
}
```

**`proguard-rules.pro` is empty.** When minification is enabled, Room, Hilt, and kotlinx-serialization all require keep rules. The file needs at minimum:
```
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * { @androidx.room.* <methods>; }
-keep @kotlinx.serialization.Serializable class * { *; }
```

**KSP version `2.3.6` does not match Kotlin `2.3.10`.** `libs.versions.toml:3-4`. KSP requires an exact version match with the Kotlin compiler. The correct version should be `2.3.10-1.0.X` (whatever the latest 2.3.10-compatible KSP release is).

**`org.gradle.parallel=true` is commented out** in `gradle.properties:13`. For a single-module project this has no effect, but enabling it is harmless and is good practice if modules are added.

**`material-icons-extended` is a very large dependency** (adds ~3 MB to APK). Only `Icons.Default.Add`, `Delete`, `Check`, `Search`, `Settings`, `FormatQuote`, and `Notifications` are used. Consider replacing with a smaller custom icon set or the individual icon modules once they are available.

---

## 10. Performance

**Overall assessment:** For the current feature scope, performance is not a serious concern. Two issues are worth addressing before the list grows large.

### Issues

**N+1 database query in `getAllReminders()` flow.** Already covered in section 5. With 50+ reminders, emitting the Flow on every Room change (which happens on every alarm fire) will trigger 50+ sequential queries.

~~**`ReminderWidget` opens a new Room connection on every update.**~~ **DONE Wave 10.** See Concurrency section; uses `EntryPointAccessors` + `WidgetEntryPoint.reminderRepository()`.

**Sorting is done in-memory in `HomeViewModel`.** `HomeViewModel.kt:52-57`. Room can do this in SQL (`ORDER BY` clause in the DAO). Moving the sort to SQL eliminates the client-side `sortedBy` call on every Flow emission. This matters when the list is large and the sort changes frequently.

~~**`ReminderColor` holds a `androidx.compose.ui.graphics.Color` instance in a domain enum.**~~ **DONE Wave 11** - Compose mapping is a UI extension only.

**`SortChipRow` and the category chip row in `QuotesScreen` use `Arrangement.spacedBy(8.dp)` inside a `horizontalScroll` `Row`.** These are not `LazyRow` and will measure all chips at once. With many categories this could cause jank. Consider `LazyRow` for the category chips.

---

## 11. Security

**Overall assessment:** No secrets, API keys, or credentials are present. The app is local-only. Two issues exist around alarm intents and backup.

### Issues

**`ReminderAlarmReceiver` is `exported="false"` but the intent actions are public string constants.** `ReminderAlarmReceiver.kt:46-48`. Any app that knows the action string can in principle send a broadcast if the receiver were ever changed to exported. The intent actions themselves are fine, but the `EXTRA_REMINDER_ID` is a Long with no authentication. Since the receiver is not exported this is low risk.

~~**Backup and data extraction rules are unconfigured placeholders.**~~ **DONE Wave 9 (P1-5).** `backup_rules.xml` and `data_extraction_rules.xml` exclude Room (`yapp_database` + WAL/journal) and DataStore (`files/datastore/`) from cloud backup and device-transfer. Portability remains via Settings JSON export/import.

**`requestExactAlarmPermissionIfNeeded` in `MainActivity` unconditionally navigates to system settings.** `MainActivity.kt:73-78`. This happens synchronously in `onCreate` without explanation or a rationale dialog. On first launch, users will be unexpectedly sent to the system settings screen before they have interacted with the app. Show a rationale dialog first.

**`SCHEDULE_EXACT_ALARM` permission is declared but `USE_EXACT_ALARM` is not.** For apps targeting Android 13+ and specifically designed for alarm/reminder use cases, `USE_EXACT_ALARM` (which does not require user approval) may be more appropriate than `SCHEDULE_EXACT_ALARM`. Review the permission model for the intended use case.

---

## 12. Accessibility & UX

**Overall assessment:** Basic accessibility tokens are present (most interactive elements have `contentDescription`). Several gaps exist.

### Issues

~~**`ReminderCard` switch has no accessibility label for its state.**~~ **DONE Wave 12 (P2-11, `5d0ead9`)** - `a11y_enable_reminder` / `a11y_disable_reminder` strings with the reminder message. Original note: `ReminderCard.kt:76-79`. The `Switch` has no `contentDescription`, so TalkBack will announce "Switch, on" or "Switch, off" without context about which reminder is being toggled. Add a semantic description:
```kotlin
Switch(
    checked = reminder.isActive,
    onCheckedChange = { onToggle() },
    modifier = Modifier.semantics {
        contentDescription = if (reminder.isActive) "Disable ${reminder.message}" else "Enable ${reminder.message}"
    }
)
```

~~**`ColorPickerRow` color swatches have no accessible label.**~~ **DONE Wave 12 (P2-12, `5d0ead9`)** - `Modifier.selectable(role = RadioButton)` + `contentDescription = reminderColor.label`. Original note: `ColorPickerRow.kt:44-66`. Clicking a color dot has no `contentDescription` describing the color. TalkBack users cannot identify which color they are selecting. Add `contentDescription = reminderColor.label` to the `Box`.

**`EmptyStateView` icon has `contentDescription = null`.** `EmptyStateView.kt:30`. Since this is decorative this is acceptable, but the text below it ("No reminders yet") is not semantically connected. This is low priority.

**Hardcoded English UI strings throughout.** Almost all UI strings (`"Reminders"`, `"Search reminders..."`, `"Add reminder"`, `"Edit Reminder"`, etc.) are hardcoded in composables rather than referenced from `strings.xml`. This makes the app impossible to localise and inaccessible to screen reader users who rely on system-level language overrides. Extract all user-visible strings to `res/values/strings.xml`.

**No window size class handling.** The app does not respond to large-screen or foldable form factors. The home screen list would benefit from a two-pane layout on tablets. This is a P2 enhancement rather than a defect.

**`TimeWindowPicker` dialog uses `TimePicker` (clock face) inside an `AlertDialog`.** This is known to cause layout overflow on small screens. Consider `TimeInput` (text field mode) as an alternative, or use `BasicAlertDialog` with custom sizing.

---

## 13. Code Quality

**Overall assessment:** The code is generally readable and follows Kotlin conventions. The issues below are non-blocking but worth addressing.

### Issues

**`formatMinutes` is duplicated.** The same private function appears in both `TimeWindowPicker.kt:135-145` and `PdfExporter.kt:99-109`. Extract to a shared utility, e.g., `TimeFormatUtils.kt` in a `util` package.

**`SettingsScreen.kt` accesses `ReminderRepository` via a comment-acknowledged hack.** The `pdfLauncher` callback shows a Toast saying "PDF export started..." but never exports anything (`SettingsScreen.kt:59-61`). The PDF export and JSON export are both non-functional stubs. This is unfinished work shipped in a broken state.

**Magic number `540` and `1260` for default time windows appear in four places.** `EditorUiState.kt:26-27`, `UserPreferences.kt:20-21`, `Reminder.kt:12-13`, and `AppModule.kt` implicitly. Extract these to a `ReminderDefaults` object.

**`DAILY_RESCHEDULE_REQUEST_CODE = Int.MAX_VALUE - 1` in `ReminderSchedulerImpl`.** A comment explaining why this specific value was chosen would help. More importantly, the hash-based `generateRequestCode` could theoretically collide with this value (though the `% (Int.MAX_VALUE - 10)` bound makes it unlikely).

**`ReminderEditorViewModel` holds `existingReminder: Reminder?` as mutable state** (`ReminderEditorViewModel.kt:47`). This is an unencapsulated side-channel outside the `_uiState` StateFlow, which makes the ViewModel harder to reason about. Store the editing context inside `EditorUiState` or derive it from the loaded reminder ID.

**`QuotesViewModel` uses `combine(...) { a, b -> Pair(a, b) }.flatMapLatest { (a, b) -> ... }`** (`QuotesViewModel.kt:54-62`). This is more verbose than needed:
```kotlin
// Simplified
private val quotes = selectedCategory.combine(searchQuery) { category, query ->
    when {
        query.isNotBlank() -> quoteRepository.searchQuotes(query)
        category != null -> quoteRepository.getQuotesByCategory(category)
        else -> quoteRepository.getAllQuotes()
    }
}.flatMapLatest { it }
```

~~**`getParcelableExtra` with explicit type cast in `ReminderEditorScreen.kt:77`**~~ **DONE Wave 12 (P2-9, `37bc21d`)** via `IntentCompat.getParcelableExtra(...)`. Original note - uses the deprecated API:
```kotlin
result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
```
Use the API-33+ overload with a type parameter or the compat wrapper:
```kotlin
result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
```

~~**`DarkModePreference` is defined in `ui/theme/Theme.kt`**~~ **DONE Wave 12 (P2-8, `9ff7249`)** - now `domain/model/DarkModePreference.kt`.

**`RandomTimeGenerator` fallback can emit duplicate minutes.** (Found Wave 12.) When the window is too small to space `count` values, the evenly-spread fill-in values are appended without checking against the random picks already in the list, so two alarms can land on the same minute (same notification id, so the user sees one notification but two `PendingIntent`s are registered). Low impact; dedupe or shift colliding fill-ins by one minute.

**Pre-existing compiler warning** `UserPreferencesDataStore.kt:30` - "This annotation is currently applied to the value parameter only, but in the future it will also be applied to field" for `@ApplicationContext private val context`. Harmless today; Kotlin 2.x will change the default annotation target. Use `@param:ApplicationContext` to silence.

---

## 14. Quick Wins vs. Larger Refactors

### P0 - Critical (fix before shipping)

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| P0-1 | `isMinifyEnabled = false` in release build - dead code and potential reverse engineering exposure | `app/build.gradle.kts:29` | S |
| P0-2 | Double-schedule bug in `ReminderEditorViewModel.save()` - active reminders get two alarms on edit | `ReminderEditorViewModel.kt:201-210` | S |
| P0-3 | Broken undo in swipe-to-delete - delete fires immediately, undo is a no-op | `HomeScreen.kt:141-155` | M |

### P1 - High Priority (next sprint)

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| P1-1 | N+1 query in `getAllReminders` / `searchReminders` - use `@Relation` + `@Transaction` | `ReminderRepositoryImpl.kt:19-33` | M |
| P1-2 | ~~`ReminderWidget` creates a new Room DB connection on every update~~ **DONE Wave 5 (tap) + Wave 10 (EntryPointAccessors residual)** | `ReminderWidget.kt` / `WidgetEntryPoint.kt` | M |
| P1-3 | ~~No tests~~ **DONE Wave 5/7/8b/12** - 44 unit tests: Home (8), Editor (11), Settings (9), Quotes (7), RandomTimeGenerator (8), placeholder (1) | project-wide | L |
| P1-4 | ~~Bare `CoroutineScope` in `BroadcastReceiver`s - replace with structured scopes~~ **DONE Wave 8** | `ReminderAlarmReceiver.kt`, `BootReceiver.kt`, `NotificationActionReceiver.kt` | S |
| P1-5 | ~~`backup_rules.xml` / `data_extraction_rules.xml` unconfigured~~ **DONE Wave 9** | `app/src/main/res/xml/` | S |
| P1-6 | `SettingsScreen` PDF/JSON export stubs are broken / non-functional | `SettingsScreen.kt:53-91` | M |
| P1-7 | ~~`exportSchema = false`~~ **DONE Wave 9** - schema at `app/schemas/.../YappDatabase/1.json` | `YappDatabase.kt` | S |

### P2 - Medium Priority (technical debt)

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| P2-1 | ~~`ReminderColor` imports Compose types into domain layer~~ **DONE Wave 11** - UI ext `ReminderColor.color` in `ui/theme/ReminderColorExt.kt` | `domain/model/ReminderColor.kt` | S |
| P2-2 | ~~`UserPreferencesDataStore` has no interface~~ **DONE Wave 7** (`PreferencesDataSource`) | `data/preferences/UserPreferencesDataStore.kt` | S |
| P2-3 | ~~Navigation side-effect via lambda in `save(onSuccess)`~~ **DONE Wave 12** (`2072cff`, `EditorEvent.Saved` channel) | `ReminderEditorViewModel.kt` | S |
| P2-4 | ~~`searchExpanded` lost on config change~~ **DONE Wave 12** (`9d092d6`, `rememberSaveable`) | `HomeScreen.kt`, `QuotesScreen.kt` | S |
| P2-5 | ~~Hardcoded English strings in composables - extract to `strings.xml`~~ **DONE Wave 13** (guarded by `StringAndTokenGuardTest`) | project-wide UI | M |
| P2-6 | ~~`formatMinutes` duplication - extract to shared utility~~ **DONE Wave 13** (`util/TimeFormatters.kt`) | `TimeWindowPicker.kt`, `PdfExporter.kt` | S |
| P2-7 | `activeDays` CSV parsing duplicated in 3 places - add Room TypeConverter | `EntityMappers.kt:17`, `ReminderEditorViewModel.kt:78`, `UserPreferencesDataStore.kt:47` | S |
| P2-8 | ~~`DarkModePreference` in UI package referenced by data layer~~ **DONE Wave 12** (`9ff7249`) | `domain/model/DarkModePreference.kt` | S |
| P2-9 | ~~`getParcelableExtra` deprecated API~~ **DONE Wave 12** (`37bc21d`, `IntentCompat`) | `ReminderEditorScreen.kt` | S |
| P2-10 | ~~`requestExactAlarmPermissionIfNeeded` skips rationale dialog - add explanation before redirecting to settings~~ **DONE Wave 13** (in-app `ExactAlarmBanner` in `HomeScreen` with `LifecycleResumeEffect`) | `HomeScreen.kt` | S |
| P2-11 | ~~`ReminderCard` switch missing accessibility description~~ **DONE Wave 12** (`5d0ead9`) | `ReminderCard.kt` | S |
| P2-12 | ~~`ColorPickerRow` swatches missing `contentDescription`~~ **DONE Wave 12** (`5d0ead9`) | `ColorPickerRow.kt` | S |

### P3 - Low Priority / Nice to Have

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| P3-1 | Sorting reminders in SQL rather than in-memory | `HomeViewModel.kt:52-57` + `ReminderDao` | S |
| P3-2 | `ReminderSchedulerImpl` should live in `data`/`notification`, not `domain/scheduler` | `domain/scheduler/ReminderSchedulerImpl.kt` | M |
| P3-3 | `material-icons-extended` dependency adds ~3 MB to APK - use only needed icons | `app/build.gradle.kts:59` | S |
| P3-4 | `ReminderEditorViewModel` holds `existingReminder` outside StateFlow | `ReminderEditorViewModel.kt:47` | S |
| P3-5 | Large-screen / two-pane layout for tablet support | `HomeScreen.kt` | L |
| P3-6 | ~~`DAO @Singleton` annotation missing on provider methods~~ **DONE Wave 12** (`ec3e6d2`) | `AppModule.kt` | S |
| P3-7 | Magic number defaults (540, 1260) duplicated in 4 places | multiple files | S |
| P3-8 | `updateReminder` delete-all-then-insert loses action item completion history | `ReminderRepositoryImpl.kt:56-62` | M |

### Wave 12 Follow-Ups (all closed in Waves 13–14)

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| W12-1 | ~~`rescheduleAllReminders()` on every `onCreate` reshuffles today's alarms and can leave more than `frequencyPerDay` alarms pending~~ **DONE Wave 14** (`scheduleReminder` cancels existing slots first; `MainActivity` & `HomeViewModel` call `ensureRemindersScheduled()`; covered by `ReminderSchedulerImplTest`) | `MainActivity.kt`, `ReminderSchedulerImpl.kt` | M |
| W12-2 | ~~`ReminderEditorViewModel.save()` has no failure path; `isSaving` sticks at `true` if the repository throws~~ **DONE Wave 14** (`try/catch/finally` with `CancellationException` rethrow, `EditorEvent.SaveFailed`, snackbar + Reject haptic, unit tests) | `ReminderEditorViewModel.kt`, `ReminderEditorScreen.kt` | S |
| W12-3 | ~~Collapsing the search bar keeps the query filtering the list with no indicator~~ **DONE Wave 13** (clears `searchQuery` on collapse in `HomeScreen` & `QuotesScreen`) | `HomeScreen.kt`, `QuotesScreen.kt` | S |
| W12-4 | ~~`RandomTimeGenerator` small-window fallback can emit duplicate minutes~~ **DONE Wave 14** (selects nearest unused minute inside window; unit-tested across seeds) | `RandomTimeGenerator.kt` | S |
| W12-5 | ~~`ReminderAlarmReceiver` DB read has no timeout~~ **DONE Wave 14** (`withTimeoutOrNull(8_000L)` in `ReminderAlarmReceiver`, `BootReceiver`, `NotificationActionReceiver`) | `notification/*Receiver.kt` | S |
| W12-6 | ~~Compiler warning: annotation target on `@ApplicationContext private val context`~~ **DONE Wave 14** (`@param:ApplicationContext` on `UserPreferencesDataStore` & `BundledQuotesLoader`) | `UserPreferencesDataStore.kt`, `BundledQuotesLoader.kt` | S |
