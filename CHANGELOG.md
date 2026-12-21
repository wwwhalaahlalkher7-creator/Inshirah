# Changelog

## 0.7.2 — Less effort, Quran, side menu

- Removed the personal ("لكِ") section; previously stored encrypted records are left untouched.
- Automatic approximate location (cached fix, fresh fix only when needed); manual entry removed.
- Calculation method follows the time zone unless chosen by the user.
- Qibla compass pulses and changes color when aligned.
- Fixed overlapping adhkar layout; time-based wird, tap card to count, more adhkar.
- Added Quran reader with resume, and a side menu with settings and favorites.

## 0.7.1 — Build fixes and visual/audio refresh

- Fixed two Kotlin compile errors (notification channel setup location, missing return in PIN verification).
- New plum-dark palette, serif headings, softer screen transition.
- Custom reminder chime, tap/completion sounds for adhkar and tasbih, expandable notifications.

## 0.7.0 — Notifications, reminder controls, and reliable rescheduling

- Added persistent DataStore preferences for the master prayer/adhkar reminders, each individual prayer and dhikr reminder, and sound/vibration behavior. Existing installs receive safe defaults without a database migration.
- Added a Prayer-screen notification settings card with separate controls for the five prayers, morning/evening/sleep adhkar, sound, and vibration.
- Added an explicit Android 13+ notification-permission request initiated by the user. Removed the first-launch permission prompt so the app does not request notification access before the user opens reminder settings.
- Added an exact-alarm permission shortcut for Android 12+ and an inexact `setAndAllowWhileIdle` fallback when special access is unavailable or revoked.
- Added separate Android notification channels for prayer and adhkar across sound/vibration combinations, respecting the user's channel-level Android settings and default notification ringtone.
- Kept only the next enabled reminder scheduled. Disabled or invalidated alarms are ignored when delivered, then the next enabled reminder is calculated.
- Reschedule reminders after boot, app replacement, system date/time changes, timezone changes, and exact-alarm permission grants.
- Sunrise remains a timetable-only event and is excluded from reminder scheduling.
- Removed the automatic suppression of prayer notifications based on cycle-tracking records. Reminder preferences are user-controlled and do not infer religious rulings from private health-related tracking.
- Added schedule-policy tests for independent master switches, individual reminders, no sunrise alert, disabled stale alarms, and next-enabled-event selection.
- No new third-party dependency, backend service, network permission, or Room schema migration was added.


## 0.6.0 — Personal tracking, cycle calendar, qada history, and PIN privacy

- Added a cycle calendar that distinguishes recorded days from an estimated upcoming window.
- Cycle estimates now require two recent consecutive valid intervals and show a variable range; a recent irregular gap resets the forecast, and no default 28-day estimate is presented.
- Added completed historical period entry, date correction for starts and ends, confirmed deletion, and overlap/order validation.
- Added a qada history with dated signed changes, persisted inside the existing AES-256-GCM encrypted personal vault.
- Upgraded the personal-vault binary codec to v2 and retained decoder support for existing v1 records; no Room migration was needed.
- Added optional six-digit PIN access for the personal tab, backed by a non-exportable Android Keystore HMAC key and progressive failed-attempt lockout.
- Relocks the private section after leaving the tab or sending the app to the background, including when Compose receives a wrapped Activity context.
- Removed the cycle-active status from the Home screen so it is not disclosed outside the private section.
- Prevented resetting an already configured PIN without verifying the current PIN; serialized PIN change/disable operations and bounded corrupted retry counters.
- Removed period-length-to-qada auto-add; qada balance changes are always user-entered.
- Added tests for v1/v2 vault compatibility, qada history, cycle-estimate requirements, Arabic/ASCII PIN digits, and lockout timing.
- No new third-party dependencies, backend, network use, or Android permissions.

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
- Restricted compass sensor updates to the resumed Prayer screen, refresh when the selected location changes, and unregister on pause or when leaving the screen.
- Added tests for calculation presets, Asr madhab differences, high latitudes, timezone conversion, Qibla bearings, invalid coordinates, and schedule behavior.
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
