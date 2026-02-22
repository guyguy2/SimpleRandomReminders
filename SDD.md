# Simple Random Reminders - Software Design Document

## Architecture: MVVM + Repository Pattern

```
UI (Compose Screens) -> ViewModel -> Repository -> Data Sources (Room, DataStore)
                                  -> Scheduler (AlarmManager)
```

---

## Package Structure

```
com.happypuppy.simplerandomreminders/
  MainActivity.kt
  YappApplication.kt
  data/
    local/
      YappDatabase.kt
      dao/ (ReminderDao, ActionItemDao, QuoteDao)
      entity/ (ReminderEntity, ActionItemEntity, QuoteEntity)
      converter/Converters.kt
    preferences/UserPreferencesDataStore.kt
    repository/ (ReminderRepository, QuoteRepository, PreferencesRepository + Impls)
  di/ (AppModule, RepositoryModule)
  domain/
    model/ (Reminder, ActionItem, Quote, ReminderColor, SortMode)
    scheduler/ (ReminderScheduler, ReminderSchedulerImpl, RandomTimeGenerator)
  notification/ (ReminderNotificationManager, ReminderAlarmReceiver, BootReceiver, NotificationActionReceiver)
  ui/
    navigation/ (YappNavGraph, YappRoute)
    theme/ (Color, Theme, Type, Shape)
    components/ (YappTopBar, ConfirmationDialog)
    screen/
      home/ (HomeScreen, HomeViewModel, components/)
      editor/ (ReminderEditorScreen, ReminderEditorViewModel, components/)
      settings/ (SettingsScreen, SettingsViewModel)
      quotes/ (QuotesScreen, QuotesViewModel)
  widget/ (ReminderWidget, ReminderWidgetReceiver)
  util/ (PdfExporter, JsonBackupManager, NotificationPermissionHelper)
```

---

## Database Schema

### reminders table

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generate |
| message | String | Reminder text |
| colorHex | String | Color hex code (e.g., "#35B5B5") |
| isActive | Boolean | Whether reminder is enabled |
| frequencyPerDay | Int | Number of notifications per day (1-9) |
| timeWindowStartMinutes | Int | Start of window in minutes from midnight |
| timeWindowEndMinutes | Int | End of window in minutes from midnight |
| activeDays | String | Comma-separated day numbers (1=Mon, 7=Sun) |
| notificationSoundUri | String? | Custom sound URI, null for default |
| createdAt | Long | Creation timestamp |
| updatedAt | Long | Last update timestamp |

### action_items table

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generate |
| reminderId | Long | FK -> reminders.id, CASCADE delete |
| question | String | Yes/no question text |
| isCompleted | Boolean | Whether answered yes |
| completedAt | Long? | When answered, null if not |

### quotes table

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generate |
| text | String | Quote text |
| author | String | Attribution |
| category | String | motivation, mindfulness, health, gratitude |

Pre-seeded from `res/raw/quotes.json` on first launch via Room's `createFromAsset` callback.

---

## Notification Scheduling Algorithm

1. **Daily reschedule**: At 00:01 each day, a master alarm fires that generates new random times for all active reminders
2. **Random time generation**: For each reminder, generate N random times within [startMinutes, endMinutes] with minimum spacing enforced (prevents clustering). Minimum spacing = window size / (frequency * 2).
3. **AlarmManager**: Use `setExactAndAllowWhileIdle()` for each individual notification time
4. **Boot recovery**: `BootReceiver` reschedules all alarms after device reboot
5. **Safety net**: Re-verify scheduling on every app open (MainActivity.onCreate)

### Request Code Scheme

Request codes for PendingIntents are derived from: `abs((reminderId * 10000 + dayOfYear * 10 + index).hashCode() % Int.MAX_VALUE)` to avoid collisions and overflow.

### Notification Actions

For reminders with action items, the notification includes "Yes" and "No" action buttons. `NotificationActionReceiver` handles button presses and updates the action item in the database.

---

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| Room runtime + ktx | 2.8.4 | Local database |
| Room compiler (KSP) | 2.8.4 | Annotation processing |
| KSP plugin | 2.3.5 | Kotlin Symbol Processing |
| Hilt Android | 2.56 | Dependency injection |
| Hilt compiler (KSP) | 2.56 | DI annotation processing |
| Hilt Navigation Compose | 1.2.0 | ViewModel injection in nav |
| Navigation Compose | 2.9.7 | Screen navigation |
| DataStore Preferences | 1.1.7 | Settings persistence |
| Glance AppWidget | 1.1.1 | Home screen widget |
| Glance Material 3 | 1.1.1 | Widget theming |
| Kotlinx Serialization JSON | 1.8.1 | JSON backup/export |
| Kotlinx Coroutines Android | 1.10.2 | Async operations |

---

## Key Design Decisions

### Why AlarmManager over WorkManager?
- Notifications need exact timing for the "random time" experience
- WorkManager is for deferrable work; alarm-based scheduling gives precise control
- `setExactAndAllowWhileIdle()` works in Doze mode

### Why Room over DataStore for reminders?
- Reminders have relational data (action items)
- Need complex queries (search, sort, filter by active days)
- DataStore is used only for simple key-value preferences

### Why Hilt over manual DI?
- Standard Android DI solution, integrates with ViewModel and Navigation
- Reduces boilerplate for providing database, repositories, schedulers

### Why Glance over RemoteViews?
- Compose-like API matches the rest of the app
- Material 3 theming support built in
- Simpler to maintain

---

## Implementation Phases

### Phase 1: Infrastructure
- Update gradle files with all dependencies
- Create YappApplication with @HiltAndroidApp
- Update AndroidManifest with permissions and receivers
- Update theme files with Yapp color palette and shapes

### Phase 2: Domain + Data Layer
- Domain models (Reminder, ActionItem, Quote, ReminderColor, SortMode)
- Room entities, DAOs, database, type converters
- DataStore preferences wrapper
- Repository interfaces and implementations
- DI modules (AppModule, RepositoryModule)
- Pre-bundled quotes.json

### Phase 3: Notification System
- RandomTimeGenerator algorithm
- ReminderScheduler interface + implementation
- ReminderNotificationManager (channel, notification building)
- ReminderAlarmReceiver, BootReceiver, NotificationActionReceiver
- Notification permission helper

### Phase 4: Navigation + Shared Components
- YappRoute sealed class, YappNavGraph
- YappTopBar, ConfirmationDialog

### Phase 5: Home Screen
- HomeViewModel with search/sort/toggle/delete
- ReminderCard, EmptyStateView, SortChipRow
- HomeScreen with LazyColumn, FAB, search, swipe-to-delete

### Phase 6: Editor Screen
- ReminderEditorViewModel with validation
- ColorPickerRow, TimeWindowPicker, DayOfWeekSelector, FrequencySlider
- ActionItemEditor, NotificationSoundPicker
- ReminderEditorScreen

### Phase 7: Settings + Quotes
- SettingsViewModel, SettingsScreen
- QuotesViewModel, QuotesScreen
- PdfExporter, JsonBackupManager

### Phase 8: Widget
- Glance ReminderWidget + ReminderWidgetReceiver
- reminder_widget_info.xml

### Phase 9: Polish + Wire Up
- Update MainActivity with NavHost, Hilt, permissions, channel creation
- End-to-end testing

---

## Verification Plan

1. **Build**: `./gradlew assembleDebug` compiles without errors
2. **Reminder CRUD**: Create, edit, toggle, delete reminders - verify in Room DB
3. **Notifications**: Set a reminder with 1-min window, verify notification appears
4. **Random scheduling**: Set multiple reminders, verify they arrive at different random times
5. **Boot recovery**: Reboot device, verify alarms are rescheduled
6. **Widget**: Add widget to home screen, verify it shows a reminder
7. **Search/Sort**: Search by text, sort by color/date, verify filtering
8. **Export**: Export PDF and JSON, verify file contents
9. **Import**: Import JSON backup, verify reminders are restored
10. **Theme**: Toggle dynamic color and dark mode, verify UI updates
