# PriyomPlus for Android

An independent Android companion project for [Priyom.org](https://priyom.org/), intended to help radio listeners follow scheduled numbers-station transmissions and configure their own reminders. It is not affiliated with Priyom.org.

## Downloads

- [Latest APK release](https://github.com/TheMisterEQ/Pryiom-android/releases/latest)
- [All releases and changelogs](https://github.com/TheMisterEQ/Pryiom-android/releases)
- [Build status](https://github.com/TheMisterEQ/Pryiom-android/actions)

## Requirements

- Android 8.0 (API 26) or later.
- Package ID: `pl.priyomplus`.

## Build

The project uses Java 17, Android Gradle Plugin 8.7.3, Gradle 8.9 and Android SDK 35. With the complete application source present, run:

```sh
gradle :app:assembleDebug
```

The APK is generated in `app/build/outputs/apk/debug/`.

GitHub Actions checks that the application sources and manifest are present, builds and verifies the APK, and publishes successful builds in Releases. Release versions follow the application version in Gradle; an existing release is not overwritten. The initial workflow uses a debug-signed APK for sideloading, not a Play Store production build.

## Project status

The repository currently contains the Gradle project configuration but is missing the application manifest and implementation sources. The features described above are the intended project scope; they have not yet been verified in a compiled application. A release will be published only after the complete source is committed and passes the build checks.
