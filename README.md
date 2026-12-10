# Priyom++ for Android

Independent Android companion for radio listeners following numbers-station transmission schedules from [Priyom.org](https://priyom.org/). Not affiliated with Priyom.org.

[Latest APK](https://github.com/TheMisterEQ/Pryiom-android/releases/latest) · [Releases and changelog](https://github.com/TheMisterEQ/Pryiom-android/releases) · [Build status](https://github.com/TheMisterEQ/Pryiom-android/actions)

## Features

- Import an ICS calendar file or manually configure its HTTPS URL.
- Upcoming transmissions with UTC and Europe/Warsaw local time.
- Live UTC and Polish time clocks.
- Text search with comma-separated filters combined using AND.
- Optional per-transmission or per-station reminders, with custom minute offsets.
- Notifications disabled by default; configure them using the bell button.
- Locally stored schedule and reminder preferences.
- Rescheduling after reboot.

## Installation

Android 8.0 (API 26) or newer. Download the APK from Releases and install it manually. Grant notification and exact-alarm permissions when configuring reminders. Android power-management settings may affect alarm delivery.

## Build

Java 17, Gradle 8.9, Android Gradle Plugin 8.7.3, Android SDK 35.

Run `gradle :app:assembleDebug` or build the project in Android Studio. Output: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions compiles, checks and publishes APKs from the main branch. Debug signing is used for sideloading; this is not a Play Store production build.

## Limitations

This is a prototype. The ICS parser supports explicit VEVENT records with UTC DTSTART ending in Z, not RRULE expansion. The live Priyom calendar URL and production feed format have not been verified. Refresh is manual; there is no automatic background refresh, country flags, numeric range searching, per-row countdown or English interface yet. Device-level notification behavior requires testing.

Schedule source: [Priyom.org](https://priyom.org/) (CC BY-NC-SA 4.0).
