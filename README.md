# Priyom for Android

Independent Android companion for radio listeners following numbers-station transmission schedules from [Priyom.org](https://priyom.org/). Not affiliated with Priyom.org.

[Latest APK](https://github.com/TheMisterEQ/Pryiom-android/releases/latest) · [Releases](https://github.com/TheMisterEQ/Pryiom-android/releases) · [Build status](https://github.com/TheMisterEQ/Pryiom-android/actions)

## Features

- Automatic schedule downloads from the same Priyom JSON endpoint as the [SDR++ Priyom plugin](https://github.com/TheMisterEQ/SDRPlusPlus-Priyom.org). No calendar URL or ICS import required.
- Upcoming, Completed and Archive tabs; tap the tab or swipe horizontally on the transmission list. Long-press an event in either calendar tab to archive it manually.
- Long-press a scheduled transmission to manually save Target (ID), Group Count (GC) and a multiline message with its original station, QTH, frequency, mode and UTC timestamp.
- The private SQLite archive is independent of schedule refreshes; tap a record to read its message, long-press to edit or delete after confirmation. No automatic archiving, no network uploads.
- Archive search and advanced filters are separate from schedule filters, including Target and GC; no banner, refresh button, countdown or reminder icons in the archive.
- Symmetric rolling calendar: 72 hours before and after the current UTC time. Two paginated calendar requests at launch or manual refresh, with a merged local cache. Completed events appear in descending scheduled end time, with a live negative elapsed timer measured from scheduled end. Completed coverage is measured from the end of the event (72 hours). Stable row identities preserve list selection across updates; parsed calendar data is reused by reminder scheduling. The banner, schedule link and Refresh button are shown only in Upcoming. Future events appear earliest first; ongoing events remain available in Upcoming until their scheduled end, falling back to scheduled start when no end time exists. Calendar times do not prove actual reception. No retention timer or automatic archiving.
- Table with station, QTH country flag, frequency, mode, UTC date/time, live start countdown and notification control.
- Tap station name to open its Priyom page, frequency to open Twente WebSDR tuned to the frequency/mode, or UTC time to open the station schedule.
- QTH uses case-normalized station IDs, merged catalogue cells, operator fallback, explicitly documented digital variants and missing-station Location/Country rows. Unknown or ambiguous countries are not guessed.
- Multiple frequencies in one transmission are displayed as separate entries.
- A clear-search × button removes the typed query without resetting advanced filters.
- Search by station, mode, UTC time, frequency range or time range; comma-separated filters are combined using AND.
- Optional per-transmission and per-station reminders with multiple selectable times: 60, 30, 15, 5 minutes before or at start; no default reminders.
- Global notification switch in the table header (yellow when enabled, gray when disabled; enabled by default). Muting cancels scheduled reminders without clearing station or event preferences. Unmuting schedules future reminders again.
- Recycled table rows, cached search index and debounced search; only visible countdowns are updated each second.
- Last successful schedule cached locally and retained if a download fails; errors appear in a transient Toast, with no status banner below the artwork.
- Bold UTC time above the smaller date.
- Previously scheduled notifications can operate while the app is closed, subject to Android permissions. Launching a new app activity refreshes the schedule; no continuous background network refresh is implemented.
- UTC and device-local clocks, with upcoming count and last update in a compact two-line header.
- Six UI and notification languages: English, Russian, Ukrainian, German, Spanish and Polish; persistent drop-down selection.
- Full-width original Priyom banner links to its homepage; schedule and refresh buttons overlay its sides.
- Dark navy/cyan table, active alarm highlighting, launcher icon and advanced combined filters.
- QTH search accepts country codes and localized country names. Country names also appear below their flags in the schedule table.
- Center-cropped, higher-resolution banner and balanced table columns for improved phone readability.

## QTH catalogue

All six catalogue categories, operator entries and documented Polish 11 digital variants are covered by a reviewed fallback snapshot (2026-12-15). Live catalogue data takes precedence; unknown or historical countries without current ISO flags are shown with a dash, not a guessed modern flag. Source: [Priyom.org](https://priyom.org/number-stations), CC BY-NC-SA 4.0. Flags represent the catalogue country, not necessarily the transmitter site.

## Installation

Android 8.0 (API 26) or newer. Download the APK from Releases and install manually. Grant notifications using the standard Android permission dialog on first launch (Android 13+). It is not requested when setting a reminder. Android 13+ uses the normal exact-alarm permission for the transmission calendar; Android 12 uses approximate alarms unless the user optionally enables exact alarms from the notice. Approximate alarms can be delayed by Android. Version 1.5.0 changes the application ID to `pl.priyom`; Android treats it as a new app and old data and alarms are not migrated. Remove the old app after configuring the new one to avoid duplicate notifications. Long-press the global bell for optional exact-alarm settings. CI debug signing is used; if Android rejects an update due to a different signing key, do not uninstall without understanding that this will erase the local archive and settings. Version 1.6.0 retains the package ID pl.priyom.

## Build

Java 17, Gradle 8.9, Android Gradle Plugin 8.7.3, Android SDK 35.

Run `gradle :app:assembleDebug` or build the project in Android Studio. Output: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions compiles, checks and publishes APKs from main. The public build supports six interface languages. Physical-device testing of notifications and live data delivery remains necessary. Country/QTH metadata is downloaded at launch or manual refresh and cached locally.

Schedule source: [Priyom.org](https://priyom.org/).
