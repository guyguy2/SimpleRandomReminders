# Simple Random Reminders - Google Play Store Listing & App Content Reference (`en-US`)

- **Package:** `com.happypuppy.simplerandomreminders`
- **App type:** App · Free
- **Category:** Productivity
- **Contact email:** `happypuppydev@gmail.com`
- **Website:** `https://github.com/guyguy2/SimpleRandomReminders`
- **Privacy Policy URL:** `https://guyguy2.github.io/SimpleRandomReminders/privacy.html`

---

## 1. Main Store Listing (`en-US`)

### App name (23 / 30 chars)
```text
Simple Random Reminders
```

### Short description (79 / 80 chars)
```text
Get custom reminders and rotating quotes at random times. 100% offline, no ads.
```

### Full description (~1,820 / 4,000 chars)
```text
Simple Random Reminders delivers your custom messages and curated quotes at unexpected times throughout the day, helping habits, mindfulness, posture checks, hydration, and gratitude actually stick instead of blending into a predictable alarm routine.

Set your active time window, choose how many nudges you want per day, pick which days of the week to receive them, and let the app handle the rest.

KEY FEATURES

- Random daily scheduling: Receive 1 to 9 notifications per day at random times within any time window you choose (for example, 9:00 AM to 8:00 PM).
- Flexible active days: Run reminders every day, weekdays only, weekends only, or any custom combination of days.
- Rotating quote reminders & 7 bundled quote packs: Turn any of the 7 built-in offline packs (145 curated quotes across Motivation, Positivity, Mindfulness, Health, Gratitude, Stoic Wisdom, and Habits & Focus) into a rotating reminder that delivers a fresh quote each time.
- 10 Quick Presets: Get started in seconds with ready-to-use templates for hydration, posture, breathing, movement, gratitude, and daily quotes.
- Color coding & optional emoji icons: Personalize each reminder with accent colors and optional emoji icon badges shown on cards, presets, and notifications.
- Interactive notification action items: Attach yes/no check-in questions to any reminder and answer them right from the notification shade.
- Custom sounds & live preview: Choose a dedicated notification sound per reminder and test it with a live preview.
- Home screen widget: Keep a random active reminder visible on your home screen.
- Search, sort & full local backup: Filter and sort reminders by date, color, or title; export and import JSON backups or save a formatted PDF summary.
- Clean Material 3 design: Light, Dark, and System themes with optional Material You dynamic color, large-font scaling, and adaptive layouts.

100% OFFLINE & PRIVATE

Simple Random Reminders requires no account, requests no internet permission, shows zero ads, and collects zero personal data or analytics. Your reminders stay strictly on your device.
```

### Release notes for `1.0.0 (1)` (372 / 500 chars)
```text
Initial release of Simple Random Reminders:
- Schedule custom reminders at random times (1-9x/day) within your chosen window and active days
- 7 bundled offline quote packs (145 quotes) with 1-tap rotating quote reminders
- 10 Quick Presets, color coding, optional emoji icons, and yes/no notification action items
- Home screen widget, JSON backup, PDF export, and Material 3 Light/Dark themes
```

---

## 2. Play Console App Content Declarations

- **Privacy Policy:** `https://guyguy2.github.io/SimpleRandomReminders/privacy.html`
- **App Access:** All functionality is available without special access (no login/account).
- **Ads:** No, my app does not contain ads.
- **Content Rating (IARC):** Category = Utility, Productivity, Communication, or Other; all violence/sexuality/language/controlled substance/sharing/location/purchases questions = **No** (expected rating: Everyone / PEGI 3 / USK 0).
- **Target Audience & Content:** `13-15`, `16-17`, `18+` (general productivity utility; not targeted to children under 13, does not unintentionally appeal to children).
- **Data Safety:** Does your app collect or share any of the required user data types? **No** (fully offline, no `INTERNET` permission, no SDKs, no analytics).
- **News Apps:** No.
- **COVID-19 Contact Tracing and Status Apps:** No.
- **Government Apps:** No.
- **Financial Features:** My app doesn't provide any financial features.
- **Health Apps:** My app does not have any health features.
- **Advertising ID:** No (app does not use advertising ID).
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`) Declaration:**
  - **Core functionality justification:**
    > Simple Random Reminders is a dedicated user-configured reminder and alarm scheduling app. Its core functionality requires firing user-created reminder notifications at specific randomly generated times within the user's chosen time window and active days. Exact alarms (`SCHEDULE_EXACT_ALARM`) ensure reminders are delivered reliably on time even in Doze mode without being deferred outside the user's active window.
