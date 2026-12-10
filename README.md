# Priyom++ for Android

Independent Android companion for radio listeners following numbers-station transmission schedules from [Priyom.org](https://priyom.org/). Not affiliated with Priyom.org.

[Latest APK](https://github.com/TheMisterEQ/Pryiom-android/releases/latest) · [Releases](https://github.com/TheMisterEQ/Pryiom-android/releases) · [Build status](https://github.com/TheMisterEQ/Pryiom-android/actions)

## Features

- Automatic schedule downloads from the same Priyom JSON endpoint as the [SDR++ Priyom plugin](https://github.com/TheMisterEQ/SDRPlusPlus-Priyom.org). No calendar URL or ICS import required.
- Three-day UTC calendar window; download on app launch or when the Refresh button is pressed. No periodic refresh.
- Table with station, frequency, mode, UTC date/time, live countdown and notification control.
- Multiple frequencies in one transmission are displayed as separate entries.
- Search by station, mode, UTC time, frequency range or time range; comma-separated filters are combined using AND.
- Optional per-transmission and per-station reminders with user-defined minute offsets; no default reminders.
- Last successful schedule cached locally and retained if a download fails.
- Previously scheduled notifications can operate while the app is closed, subject to Android permissions. Launching a new app activity refreshes the schedule; no continuous background network refresh is implemented.
- UTC and Poland local clocks.

## Installation

Android 8.0 (API 26) or newer. Download the APK from Releases and install manually. Grant notification and exact-alarm permissions when setting reminders. CI debug signing is used; if Android rejects an update due to a different signing key, uninstalling the old build may be necessary and will clear its local settings.

## Build

Java 17, Gradle 8.9, Android Gradle Plugin 8.7.3, Android SDK 35.

Run `gradle :app:assembleDebug` or build the project in Android Studio. Output: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions compiles, checks and publishes APKs from main. The public build uses a Polish UI. Physical-device testing of notifications and live data delivery remains necessary. The country/QTH metadata from the desktop plugin is not included in this Android build.

Schedule source: [Priyom.org](https://priyom.org/).
