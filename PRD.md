# Simple Random Reminders - Product Requirements Document

## Overview

Simple Random Reminders is an Android clone of the iOS app "Yapp Random Reminders" - an app that delivers custom reminder messages to the user's lock screen at random times within a configurable time window. Built as a fully free Material 3 / Material You app with no monetization.

- **App name**: Simple Random Reminders
- **Package**: `com.happypuppy.simplerandomreminders`
- **Theme**: Teal primary (#35B5B5), orange accent (#FF6B4A), Material You dynamic color
- **Notification icon**: Bell icon
- **Onboarding**: None - straight to empty home with "Add your first reminder" prompt
- **Quotes**: ~100 curated quotes across motivation, mindfulness, health, gratitude categories

---

## Core Features

1. **Reminder CRUD** - Create, read, update, delete custom text reminders
2. **Random Scheduling** - Deliver notifications at random times within a user-defined time window (e.g., 09:00-21:00)
3. **Frequency Control** - Set how many reminders per day (1-9)
4. **Active Days** - Choose which days of the week each reminder is active
5. **Color Coding** - Assign colors to reminders for visual organization
6. **Pause/Toggle** - Enable/disable individual reminders via toggle switch
7. **Search & Sort** - Search reminders by text, sort by date/color/alphabetical
8. **Action Items** - Attach yes/no questions to reminders (e.g., "Did I stretch?") with notification action buttons
9. **Notification Sounds** - Choose custom notification sounds per reminder
10. **Quotes Library** - Browse and convert famous quotes into reminders
11. **Home Screen Widget** - Glance widget displaying a random active reminder
12. **PDF Export** - Export all reminders as a formatted PDF
13. **JSON Backup** - Export/import reminder data as JSON
14. **Settings** - Default time window, frequency, active days, theme preferences

---

## Design Principles

- Privacy first: no accounts, no cloud, no tracking - all data stays on device
- Minimalist, clean UI with teal (#35B5B5) primary and orange (#FF6B4A) accent
- Material 3 dynamic color (Material You) support with fallback custom theme
- Dark mode support (system/light/dark)
- Edge-to-edge display

---

## Screens

### 1. Home Screen
- List of all reminders with search bar and sort chips
- Toggle switch on each reminder card to enable/disable
- Swipe-to-delete with undo snackbar
- FAB to create new reminder
- Empty state with "Add your first reminder" prompt
- Bottom navigation or top bar access to Quotes and Settings

### 2. Reminder Editor
- Text field for reminder message
- Color picker row (predefined color palette)
- Frequency slider (1-9 reminders per day)
- Time window picker (start time - end time)
- Day of week selector (checkboxes for each day)
- Notification sound picker
- Action items section (add/remove yes/no questions)
- Save/Cancel actions

### 3. Settings
- Default time window for new reminders
- Default frequency for new reminders
- Default active days for new reminders
- Appearance: dynamic color toggle, dark mode selector
- Data: export PDF, export JSON, import JSON
- About section with app version

### 4. Quotes Browser
- Browse quotes by category (motivation, mindfulness, health, gratitude)
- Category filter chips
- Each quote card has an "Add as Reminder" button
- Search within quotes

---

## Non-Functional Requirements

- Min SDK 31 (Android 12)
- Target SDK 36
- Kotlin 2.3.10 with Jetpack Compose
- Room database for local persistence
- AlarmManager for exact scheduling
- No internet permission required
- App size target: under 10MB
