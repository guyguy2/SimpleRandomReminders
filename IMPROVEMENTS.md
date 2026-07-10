# IMPROVEMENTS.md

## 1. Project Overview

Simple Random Reminders (internal codename: Yapp) is an Android app that delivers random push notifications at user-configured times throughout the day. Users create reminders with a message, color label, daily frequency (1-9x), a time window, active days of the week, optional action items (yes/no questions shown as notification buttons), and a custom notification sound. A secondary feature surfaces a bundled motivational quotes library with category filtering and the ability to promote a quote into a reminder. The app also provides a Glance-based home screen widget that shows a random active reminder. The tech stack is: Kotlin + Jetpack Compose + Material 3, Room (KSP), Hilt, DataStore Preferences, Navigation Compose (type-safe), AlarmManager for exact-alarm scheduling, and Glance for the widget. The project is a single-module Android app with package-level layering: `data`, `domain`, `di`, `ui`, `notification`, `widget`, and `util`.

---

## 2. Architecture & Module Structure

**Overall assessment:** The layering intent is sound - domain models are kept clean and the repository pattern is applied consistently. However several structural issues exist.

### Issues

**KMP not applicable.** This is a plain Android module. No multi-module Gradle setup exists.

**Domain layer leaks UI/Android types.**
`ReminderColor.kt` imports `androidx.compose.ui.graphics.Color` and color constants from `ui/theme/Color.kt`. A domain model should carry no Compose or Android dependency; this creates an upward dependency from `domain` into `ui`.

Before (`domain/model/ReminderColor.kt:4-11`):
```kotlin
import androidx.compose.ui.graphics.Color
import com.happypuppy.simplerandomreminders.ui.theme.ReminderTeal
// ...
enum class ReminderColor(val color: Color, val hex: String, val label: String)
```
After: Remove `color: Color` from the enum. Add an extension property in the `ui` layer that maps `ReminderColor` to `androidx.compose.ui.graphics.Color`.

**`ReminderSchedulerImpl` lives in `domain/scheduler/`** but it depends on `android.app.AlarmManager`, `android.content.Context`, and `notification.ReminderAlarmReceiver`. The interface belongs in `domain`; the implementation should live in `data` or `notification` to keep `domain` platform-free.

**`UserPreferencesDataStore` is a concrete class referenced directly by three ViewModels.** There is no interface, so it cannot be faked in tests. Extract an interface (`UserPreferencesRepository` or `PreferencesDataSource`).

**No convention plugins.** With a single module this is low priority, but the build file duplicates settings that would normally live in a shared plugin. Worth noting if the project ever grows.

**`exportSchema = false` in `YappDatabase`.** Schema export should be enabled (a directory checked into source control) so Room migrations can be verified and the schema documented:
```kotlin
@Database(entities = [...], version = 1, exportSchema = true)
```
Add to `build.gradle.kts`:
```kotlin
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

---

## 3. Dependency Injection

**Overall assessment:** Hilt is set up correctly. `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `@Binds`/`@Provides` split across `AppModule` and `RepositoryModule` is the right pattern.

### Issues

**DAO singletons are missing `@Singleton`.** `provideReminderDao`, `provideActionItemDao`, and `provideQuoteDao` in `AppModule.kt` lack `@Singleton`. Because `YappDatabase` is `@Singleton`, Room returns the same DAO instance regardless, but the missing annotation is misleading and could cause subtle issues if the scope were ever changed:
```kotlin
// AppModule.kt:30-36 - add @Singleton to all three
@Provides @Singleton
fun provideReminderDao(db: YappDatabase): ReminderDao = db.reminderDao()
```

**`NotificationActionReceiver` injects `ActionItemDao` directly.** This bypasses the repository layer and couples the receiver to the data layer. Inject `ReminderRepository` (or a dedicated use-case) instead so business logic and data access rules remain centralised.

**`MainActivity` uses a bare `CoroutineScope(Dispatchers.IO)` for `verifyScheduling()`.** This scope is not tied to the Activity lifecycle, so it leaks if the Activity is destroyed before the coroutine completes. Use `lifecycleScope` instead:
```kotlin
// Before (MainActivity.kt:83-85)
CoroutineScope(Dispatchers.IO).launch {
    reminderScheduler.rescheduleAllReminders()
}
// After
lifecycleScope.launch(Dispatchers.IO) {
    reminderScheduler.rescheduleAllReminders()
}
```

**`UserPreferencesDataStore` has no interface.** All four ViewModels that consume it cannot be unit-tested without a real Android `Context`. Extracting an interface and providing a fake implementation would unblock ViewModel tests.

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

**`save()` callback in `ReminderEditorViewModel` takes a lambda (`onSuccess: () -> Unit`).** Navigation side-effects should not be passed into a ViewModel as lambdas; this makes the ViewModel aware of presentation concerns and impossible to test in isolation. Use a `Channel<Unit>` or `SharedFlow` for one-shot navigation events:
```kotlin
// In ViewModel
private val _navigationEvents = Channel<Unit>(Channel.BUFFERED)
val navigationEvents = _navigationEvents.receiveAsFlow()

// Replace onSuccess() with:
_navigationEvents.send(Unit)
```
Then collect in the screen with `LaunchedEffect`.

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

**`searchExpanded` UI state is held in the composable (`HomeScreen.kt:67`, `QuotesScreen.kt:50`).** This state is lost on configuration change. Move it to the ViewModel's `UiState` if preserving it across rotations matters.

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

**`ReminderAlarmReceiver` reads the repository on `Dispatchers.IO` without a timeout.** If the database is locked or corrupted the receiver will hang indefinitely. Add a timeout:
```kotlin
withTimeout(10_000) {
    val reminder = reminderRepository.getReminderById(reminderId)
    // ...
}
```

**`QuotesViewModel.seedQuotesIfNeeded()` calls `preferencesDataStore.preferences.first()` inside `init`.** This suspends once on the first collection. It is safe but could race with the first UI subscription. It would be cleaner to check the seeded flag as part of the existing `uiState` flow derivation rather than in `init`.

**`ReminderWidget.provideGlance` creates and closes a `Room` database instance on every widget update.** `ReminderWidget.kt:31-36`. Opening and closing a Room database is expensive. This bypasses DI entirely and creates a second database connection. Use Hilt's `EntryPointAccessors` or pass the repository through a static singleton to reuse the existing database connection.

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

- `RandomTimeGenerator.generate()` - pure function, easily testable. Verify count, spacing, window boundaries, and edge cases (window smaller than count * minSpacing).
- `ReminderSchedulerImpl.generateRequestCode()` - verify no collisions for reasonable reminder ID + dayOfYear + index combinations.
- `HomeViewModel` - verify sort modes, search filtering, and toggle/delete side effects using fakes.
- `ReminderEditorViewModel` - verify save validation, the double-schedule bug (once fixed), and loading defaults.
- `EntityMappers` - round-trip tests for `toDomain` / `toEntity`.
- `JsonBackupManager` - serialization round-trip test.

**No testing dependencies for ViewModel unit tests.** `libs.versions.toml` has no entries for `kotlinx-coroutines-test`, `turbine`, `mockk`, or `robolectric`. These should be added:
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

**`ReminderWidget` opens a new Room connection on every update.** `ReminderWidget.kt:31-36`. Glance widgets can update frequently (on refresh, on app widget update broadcasts). Each update builds a new `Room.databaseBuilder`, which initialises schema validation and WAL mode setup. This is the most expensive per-call operation in the codebase. Cache the database reference or use `EntryPointAccessors`.

**Sorting is done in-memory in `HomeViewModel`.** `HomeViewModel.kt:52-57`. Room can do this in SQL (`ORDER BY` clause in the DAO). Moving the sort to SQL eliminates the client-side `sortedBy` call on every Flow emission. This matters when the list is large and the sort changes frequently.

**`ReminderColor` holds a `androidx.compose.ui.graphics.Color` instance in a domain enum.** Every `Color` object is allocated at class-load time. While small, it also prevents the domain model from being used outside of a Compose environment (e.g., in a future service or test that does not load the Compose runtime).

**`SortChipRow` and the category chip row in `QuotesScreen` use `Arrangement.spacedBy(8.dp)` inside a `horizontalScroll` `Row`.** These are not `LazyRow` and will measure all chips at once. With many categories this could cause jank. Consider `LazyRow` for the category chips.

---

## 11. Security

**Overall assessment:** No secrets, API keys, or credentials are present. The app is local-only. Two issues exist around alarm intents and backup.

### Issues

**`ReminderAlarmReceiver` is `exported="false"` but the intent actions are public string constants.** `ReminderAlarmReceiver.kt:46-48`. Any app that knows the action string can in principle send a broadcast if the receiver were ever changed to exported. The intent actions themselves are fine, but the `EXTRA_REMINDER_ID` is a Long with no authentication. Since the receiver is not exported this is low risk.

**Backup and data extraction rules are unconfigured placeholders.** `backup_rules.xml` and `data_extraction_rules.xml` contain only commented-out template content. With `android:allowBackup="true"` in the manifest, the Room database and DataStore preferences are backed up to Google Drive by default. This means reminder data (and any PII a user stores in reminder messages) may be uploaded without the user's explicit knowledge. Either:
1. Add exclusion rules for the Room database and DataStore files.
2. Set `android:allowBackup="false"` if backup is not a desired feature.
3. Implement explicit backup via the JSON export feature and exclude automatic backup.

**`requestExactAlarmPermissionIfNeeded` in `MainActivity` unconditionally navigates to system settings.** `MainActivity.kt:73-78`. This happens synchronously in `onCreate` without explanation or a rationale dialog. On first launch, users will be unexpectedly sent to the system settings screen before they have interacted with the app. Show a rationale dialog first.

**`SCHEDULE_EXACT_ALARM` permission is declared but `USE_EXACT_ALARM` is not.** For apps targeting Android 13+ and specifically designed for alarm/reminder use cases, `USE_EXACT_ALARM` (which does not require user approval) may be more appropriate than `SCHEDULE_EXACT_ALARM`. Review the permission model for the intended use case.

---

## 12. Accessibility & UX

**Overall assessment:** Basic accessibility tokens are present (most interactive elements have `contentDescription`). Several gaps exist.

### Issues

**`ReminderCard` switch has no accessibility label for its state.** `ReminderCard.kt:76-79`. The `Switch` has no `contentDescription`, so TalkBack will announce "Switch, on" or "Switch, off" without context about which reminder is being toggled. Add a semantic description:
```kotlin
Switch(
    checked = reminder.isActive,
    onCheckedChange = { onToggle() },
    modifier = Modifier.semantics {
        contentDescription = if (reminder.isActive) "Disable ${reminder.message}" else "Enable ${reminder.message}"
    }
)
```

**`ColorPickerRow` color swatches have no accessible label.** `ColorPickerRow.kt:44-66`. Clicking a color dot has no `contentDescription` describing the color. TalkBack users cannot identify which color they are selecting. Add `contentDescription = reminderColor.label` to the `Box`.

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

**`getParcelableExtra` with explicit type cast in `ReminderEditorScreen.kt:77`** uses the deprecated API:
```kotlin
result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
```
Use the API-33+ overload with a type parameter or the compat wrapper:
```kotlin
result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
```

**`DarkModePreference` is defined in `ui/theme/Theme.kt`** but is referenced by `UserPreferencesDataStore` (data layer) and `SettingsViewModel` (presentation layer). A domain-level enum would remove the data layer's dependency on the UI package.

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
| P1-2 | `ReminderWidget` creates a new Room DB connection on every update - use EntryPointAccessors | `ReminderWidget.kt:31-36` | M |
| P1-3 | No tests - add `kotlinx-coroutines-test`, `turbine`, and at minimum test `RandomTimeGenerator` and `HomeViewModel` | project-wide | L |
| P1-4 | ~~Bare `CoroutineScope` in `BroadcastReceiver`s - replace with structured scopes~~ **DONE Wave 8** | `ReminderAlarmReceiver.kt`, `BootReceiver.kt`, `NotificationActionReceiver.kt` | S |
| P1-5 | `backup_rules.xml` / `data_extraction_rules.xml` are unconfigured - user reminder data backs up to Google by default | `app/src/main/res/xml/` | S |
| P1-6 | `SettingsScreen` PDF/JSON export stubs are broken / non-functional | `SettingsScreen.kt:53-91` | M |
| P1-7 | `exportSchema = false` prevents migration verification - enable and commit schema | `YappDatabase.kt:16` | S |

### P2 - Medium Priority (technical debt)

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| P2-1 | `ReminderColor` imports Compose types into domain layer - extract color mapping to UI layer | `domain/model/ReminderColor.kt` | S |
| P2-2 | `UserPreferencesDataStore` has no interface - blocks ViewModel unit testing | `data/preferences/UserPreferencesDataStore.kt` | S |
| P2-3 | Navigation side-effect via lambda in `save(onSuccess)` - use `Channel`/`SharedFlow` | `ReminderEditorViewModel.kt:157` | S |
| P2-4 | `searchExpanded` lost on config change - move to ViewModel UiState | `HomeScreen.kt:67`, `QuotesScreen.kt:50` | S |
| P2-5 | Hardcoded English strings in composables - extract to `strings.xml` | project-wide UI | M |
| P2-6 | `formatMinutes` duplication - extract to shared utility | `TimeWindowPicker.kt:135`, `PdfExporter.kt:99` | S |
| P2-7 | `activeDays` CSV parsing duplicated in 3 places - add Room TypeConverter | `EntityMappers.kt:17`, `ReminderEditorViewModel.kt:78`, `UserPreferencesDataStore.kt:47` | S |
| P2-8 | `DarkModePreference` in UI package referenced by data layer - move to domain | `ui/theme/Theme.kt:56` | S |
| P2-9 | `getParcelableExtra` deprecated API - use type-safe overload | `ReminderEditorScreen.kt:77` | S |
| P2-10 | `requestExactAlarmPermissionIfNeeded` skips rationale dialog - add explanation before redirecting to settings | `MainActivity.kt:73-78` | S |
| P2-11 | `ReminderCard` switch missing accessibility description | `ReminderCard.kt:76-79` | S |
| P2-12 | `ColorPickerRow` swatches missing `contentDescription` | `ColorPickerRow.kt:44-66` | S |

### P3 - Low Priority / Nice to Have

| # | Issue | Location | Effort |
|---|-------|----------|--------|
| P3-1 | Sorting reminders in SQL rather than in-memory | `HomeViewModel.kt:52-57` + `ReminderDao` | S |
| P3-2 | `ReminderSchedulerImpl` should live in `data`/`notification`, not `domain/scheduler` | `domain/scheduler/ReminderSchedulerImpl.kt` | M |
| P3-3 | `material-icons-extended` dependency adds ~3 MB to APK - use only needed icons | `app/build.gradle.kts:59` | S |
| P3-4 | `ReminderEditorViewModel` holds `existingReminder` outside StateFlow | `ReminderEditorViewModel.kt:47` | S |
| P3-5 | Large-screen / two-pane layout for tablet support | `HomeScreen.kt` | L |
| P3-6 | `DAO @Singleton` annotation missing on provider methods | `AppModule.kt:30-36` | S |
| P3-7 | Magic number defaults (540, 1260) duplicated in 4 places | multiple files | S |
| P3-8 | `updateReminder` delete-all-then-insert loses action item completion history | `ReminderRepositoryImpl.kt:56-62` | M |
