# Priyom for Android

Independent Android companion for radio listeners following numbers-station transmission schedules from [Priyom.org](https://priyom.org/). Not affiliated with Priyom.org.

[Download latest APK](https://github.com/TheMisterEQ/Pryiom-android/releases/latest) · [All releases](https://github.com/TheMisterEQ/Pryiom-android/releases) · [Build status](https://github.com/TheMisterEQ/Pryiom-android/actions)

## Experimental widget seconds (LAB4, separate APK)

LAB4 uses the native Chronometer and direct collection adapter. 256 layout aliases separate recycler pools and each row snapshot has a unique root ID to force inflation rather than reapplying unrelated views. Timers are stopped, hidden, assigned format before base, then shown and started. Native rounding matches the app. A new widget root layout identity forces recreation of the old one-type adapter. Native seconds start enabled on upgrade. Header Start-in * indicates a limited 48/16-row test; ! indicates full minute fallback. No foreground service or per-second app updates. System visibility callbacks are still outside app control, so actual One UI ticking and scrolling require device testing. Stable 1.8.4 remains untouched.

## Features

- Three tabs: Upcoming, Completed and Archive. Tap a tab or drag horizontally for an animated, finger-following page transition. Short cancelled drags return to the original page. The header stays fixed; each page keeps its own search, filters and scroll position.
- Upcoming: future and ongoing events from the common downloaded calendar, start countdown, reminder controls and the original Priyom banner with Schedule and Refresh buttons.
- Completed: past events from the same downloaded calendar, newest first, with a live negative elapsed-time counter. No banner or reminder controls.
- Archive: manually saved transmissions stored in a private local SQLite database. Archive rows show the full UTC date (dd.MM.yyyy), while Upcoming and Completed retain dd.MM. Tap the archive icon in Completed to save its station, QTH, frequency, mode, UTC timestamp, Target (ID), Group Count (GC) and multiline message. Tap an archived entry to read, edit or delete it. Long-press rows for multi-selection and batch actions. No automatic archiving or uploads.
- Schedule multi-selection by long press, select/deselect all matching rows from the action-column header, batch reminder overrides, and completed archive icons with a continuous scrollable batch editor and atomic duplicate-safe save. Long-press Archive tab to confirm clearing all records. Square 40 dp portrait / 34 dp landscape action buttons with centered icons, shared column geometry and a separate 12 dp cyan fast-scroll gutter on all lists; archive filtering runs in a cancellable background worker. Compact landscape toolbar and single-line cells; in-place orientation changes retain filters, selection and scroll.
- Message transcription: Auto grouping uses documented payload widths (E11 family, Russian 6/7 numeric modes, M01, V13); unknown or variable formats stay unformatted. Manual 3/4/5/6 or Off. Only edited numeric tokens are split; notes, question marks, leading zeros and existing text are preserved. Live GC comparison and optional save-anyway confirmation in single and batch editors. Batch warnings identify station, UTC, frequency, target and return to the chosen card. No decoder or automatic GC rewriting. Format references: [E11](https://priyom.org/number-stations/english/e11), [V13](https://priyom.org/number-stations/other/v13), [XPA2](https://priyom.org/number-stations/digital/xpa2), [Russian 6](https://priyom.org/number-stations/operators/russian-6).
- Archive validation column: green check for complete matching groups, yellow warning for structural mismatches or uncertain symbols, gray dash for unavailable checks. Tap a status for details; filter by status using the header or advanced filters. Results are cached per immutable entry and precomputed off the UI thread. Manual group format survives edits, restarts and v2 backup round trips. Existing v1 backups remain importable; Auto-only exports retain v1 compatibility.
- Archive Import and Export buttons are fixed at the bottom right. Export creates a portable, versioned .priyom backup of all entries through Android's file picker. Import validates the file and checksum before an atomic merge; identical records are skipped and existing entries are never overwritten. Backup files are not encrypted; keep them private.
- One original Priyom calendar request at launch or manual Refresh (today at 00:00 UTC through midnight three days later). The same response is cached and split locally into Upcoming and Completed. The available history is limited to the source response; no separate historical request, periodic network refresh or ICS import.
- Upcoming highlights the first 60 seconds after the scheduled start in green, then moves the event to Completed. This is a presentation window, not a confirmation of on-air activity; the original calendar timestamps and reminder timing are unchanged.
- Station, country/QTH, frequency, mode and UTC search and filters; archive additionally supports Target, GC and message search. Comma-separated search terms are combined using AND.
- Optional per-event and per-station reminders at 60, 30, 15 or 5 minutes before start, or at start. No reminders configured by default. A global switch preserves individual preferences when muted.
- Tap station, frequency or UTC time in a calendar row to open its Priyom page, tuned Twente WebSDR or station schedule.
- Empty filter results safely show the no-results state. Header filters, advanced filters and search use guarded scroll restoration, including the fast-scroll gutter. Normal-width screens use larger top-bar notification and language controls, while narrow screens preserve compact spacing.
- A framed cyan global notifications toggle sits between the clocks and language selector; long press opens permission settings. Upcoming and Completed table-header icons are independent cyan quick filters (tap to cycle all → positive → negative → all, long press to select any of the three directly). Advanced filters and Archive quality header share the same per-tab state. Multi-selection keeps select-all behavior.
- Tap the UTC / LOCAL column header to switch all three tables together. The choice is saved, including across restart; date and time follow the selected time zone and historical DST. Time filters and search use the displayed zone. Date-only imported records retain their original date and show a dash instead of an invented hour. Stored UTC timestamps, alarms and archive details stay unchanged.
- UTC and local clocks; country flags with localized names; six languages (English, Polish, German, Spanish, Russian and Ukrainian).
- Dark navy/cyan interface, recycled rows, stable row IDs, debounced search and cached calendar metadata. Only visible-page timers update every second; pages and their adapters are retained during navigation. Download failures use transient Toast notifications.

## Version 1.8.4

- Archive message details adapt to the actual content height. Short messages no longer leave a large blank space; long messages remain scrollable with the action buttons visible below.

## Version 1.8.3

- Widget table countdowns use HH:mm, rounded up to the next minute, refreshed at minute boundaries and emission transitions. Header clocks and in-app timers retain seconds. Android may defer widget alarms; exact real-time behavior is not guaranteed.
- Export a single archived record or the selected records from Manage as a normal importable .priyom backup. Full archive export is unchanged; selected exports query only the requested IDs and do not modify records.
- Archive details place Export, Copy, Edit and Close in the first action row, and Delete in its own red-outlined row with the existing confirmation.

## Version 1.8.2

- Countdown and elapsed-time cells no longer open the emission description when tapped in the app; long-press and multi-selection remain available.
- WebSDR links open for every positive frequency in both app and widget. Unsupported or unknown modulation defaults to USB; supported modes and the displayed original modulation are retained.
- Widget countdowns recreate the native timer child on each row binding to work around frozen recycled Chronometer views; timers share a wall-clock-to-monotonic-clock offset. No per-second collection refresh. Launcher behavior requires device validation.

## Version 1.8.1

- Compact widget header: clocks closer together and both controls inset from the edges.
- Active scheduled transmissions display a localized, two-line, bold white “On air now” label (Polish: “Aktualnie nadaje”) instead of a dash, in both the app and widget. The green 60-second presentation window is unchanged.

## Version 1.8

- Resizable, vertically scrolling Upcoming home-screen widget with shared schedule, filters, language, global notification switch, UTC/LOCAL header, station links and manual refresh.
- UTC and local clocks and countdowns use native host-side clock views; schedule refresh is shared and coalesced. Exact transition timing depends on Android alarm permission and launcher behavior.
- Copy one or many selected entries on all three tabs; archived entries include target, group count and the full message. Archive details also offer Copy.

## QTH catalogue

Country information is sourced from [Priyom.org](https://priyom.org/number-stations), CC BY-NC-SA 4.0, with a verified fallback catalogue. Live data takes precedence. Unknown or ambiguous countries are not guessed; catalogue country does not necessarily identify the transmitter site.

## Installation

Android 8.0 (API 26) or newer. Download the APK from Releases and install manually. The package ID is `pl.priyom`.

On Android 13 and later, notification permission is requested on first launch. Long-press the global bell to open optional exact-alarm settings; approximate alarms may be delayed by Android.

The APK uses CI debug signing. Updates require a matching signature. Uninstalling the app erases its local archive and settings. The legacy package `pl.priyomplus` is separate and its data is not automatically migrated.

## Build

Java 17, Gradle 8.9, Android Gradle Plugin 8.7.3, Android SDK 35.

Run `gradle :app:assembleDebug` or build in Android Studio. Output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs QTH, archive and calendar regression tests, validates the APK and publishes releases with SHA-256 checksums. Physical-device testing of notifications, historical calendar delivery and the interface remains necessary.

Schedule source: [Priyom.org](https://priyom.org/).
