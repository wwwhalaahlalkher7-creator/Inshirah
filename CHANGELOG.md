# Changelog

## 0.5.1 — Build fix and motion polish

- Fixed compilation: replaced icons absent from material-icons-core and removed an invalid import.
- CI now runs on JDK 25 so unit tests can load the Adhan library classes (app bytecode stays Java 17).
- Direction-aware spring screen transitions; calmer navigation and header animation.
- Cards animate once, respond to presses, and resize smoothly.
- Highlighted the next prayer; fixed button contrast on the gradient card; smoothed the Qibla needle.

## 0.5.0 — Adhkar, favorites, history, and Tasbih

- Added a Room 1→2 migration that introduces persistent adhkar favorites and customizable Tasbih counters without rebuilding or clearing existing tables.
- Added a local favorites collection for the existing curated adhkar entries.
- Added Arabic-aware in-section search across the dhikr text, category, tags, and source reference.
- Added source references to the current curated dhikr collection; moved daily istighfar into a general daily category instead of presenting it as an evening-only item.
- Added separate persisted Tasbih counters, five starter counters, custom counters, editable targets, decrement, reset, and custom-counter deletion.
- Clarified that a Tasbih target is a personal tracking goal, not a prescribed religious count.
- Preserved historical daily adhkar progress; the previous behavior that deleted older days when opening the screen has been removed.
- Added a recent seven-day activity summary and tests for dhikr content invariants and Tasbih input/arithmetic rules.
- Kept the app offline-first, without new external libraries, backend services, or permissions.
- Retained minSdk 26, targetSdk 36, compileSdk 37.2, ARM32/ARM64, and the existing brand palette.

## 0.4.0 — Prayer calculation and live Qibla

- Replaced the preliminary solar approximation with the offline MIT-licensed Adhan Kotlin engine (`com.batoulapps.adhan:adhan2:0.0.7`).
- Added eleven named calculation presets, configurable Shafi/Hanafi Asr calculation, and automatic or manual high-latitude rules.
- Preserved the library's returned UTC instants as epoch milliseconds; UI formatting converts them to the device time zone exactly once, including local DST rules.
- Fixed the unsafe implicit Makkah default: a location must now be selected before local prayer times are shown.
- Preserved migration of existing latitude, longitude, and calculation-method keys; added local location label and prayer calculation preferences.
- Added a Prayer screen with current-location acquisition through Android LocationManager and manual offline coordinate entry.
- Added a sensor-driven Qibla compass using rotation vector, with accelerometer/magnetometer fallback, true-north declination correction, and digital bearing when sensors are unavailable.
- Restricted compass sensor updates to the resumed Prayer screen; magnetic declination refreshes when the selected location changes, and listeners stop on pause or navigation away.
- Added the Prayer destination to bottom navigation and moved calculation/location configuration out of the home dashboard.
- Added tests for all calculation presets, Asr madhab differences, high latitudes, timezone conversion, Qibla bearings, invalid coordinates, and schedule behavior.
- Added Adhan Kotlin MIT attribution and third-party notice.

## 0.3.0 — Local persistence and privacy foundation

- Added Room 2.8.5 for daily adhkar progress and structured local records.
- Added Preferences DataStore 1.3.0 for prayer settings, with a one-time migration of legacy `lat`, `lon`, and `method` preferences.
- Added an encrypted personal vault using AES-256-GCM and a non-exportable Android Keystore key.
- Added transactional legacy-data migration and persistent daily adhkar counts.
- Kept `allowBackup=false`; no backend or cloud dependency was introduced.

## 0.2.0 — Feature-first structure and visual identity

- Reorganized the single-module application into feature-first packages.
- Added the approved 60/30/10 brand palette: 60% `#636363`, 30% `#000000`, and 10% gradient `#A576AD` to `#FF7BE1`.

## 0.1.1 — Foundation and build pipeline

- Added the Gradle Version Catalog, pinned build toolchain, wrapper bootstrap, unit tests, policy validation, and GitHub Actions workflows.
