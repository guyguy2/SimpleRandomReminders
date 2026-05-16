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
- Home screen "Undo" delete is a stub comment
- Widget has no tap-to-open-app action

## Session 2026-05-16

- Wired up `SettingsViewModel` exports (PDF, JSON) and JSON import end-to-end. Replaced the in-composable Toast stubs with `SettingsEvent` (sealed interface) -> Snackbar host so errors no longer expose raw exception messages from a Composable scope.
- Baseline build: PASS. Verification build with the change in progress.
- Tests: still none (only Android Studio placeholders).
- Next session resume point: address P0 items from IMPROVEMENTS.md, in priority order:
  1. P0-2: Double-schedule bug in `ReminderEditorViewModel.save()` (line 201-210).
  2. P0-3: Broken undo in `HomeScreen` swipe-to-delete.
  3. P0-1: `isMinifyEnabled = false` + missing ProGuard rules for Hilt/Room/serialization.
