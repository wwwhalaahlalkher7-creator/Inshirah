# إنشراح — Inshirah

تطبيق Android أصلي لمواقيت الصلاة والأذكار والمتابعة الشخصية، مع أولوية العمل دون اتصال واحترام خصوصية المستخدم.

## Current development release

- Version: `0.7.0` (version code `11`)
- Application ID: `com.inshirah.app`
- Kotlin + Jetpack Compose
- Single-module, feature-first architecture
- Minimum Android: 8.0 (API 26)
- Target SDK: 36
- Compile SDK: Android 17 API 37.2
- Native ABI policy: ARM32 `armeabi-v7a` + ARM64 `arm64-v8a`

## Brand identity

- 60% plum dark: `#17121B`
- 30% black: `#251D2B`
- 10% accent gradient: `#B48CE0` → `#FF8FCF`

## v0.7.0 reminders and notification reliability

- Added independent switches for prayer reminders, each of the five prayers, adhkar reminders, and each morning/evening/sleep adhkar reminder.
- Added local sound and vibration preferences. Notifications use separate Android channels for prayer and adhkar and for each sound/vibration combination; users can further customize channel sounds in Android settings.
- Notification permission is requested only when the user chooses to enable notifications from the Prayer settings, not automatically on first app launch.
- Exact-alarm access can be requested from the same settings card. When unavailable, the app retains an inexact idle-compatible fallback and explains that delivery may be delayed.
- The next enabled event is the only alarm maintained by AlarmManager. Alarms are recalculated after boot, app replacement, manual date/time changes, timezone changes, and exact-alarm permission grants.
- Sunrise remains visible in the timetable but is never scheduled as a notification.
- Prayer notifications are not suppressed based on cycle-tracking data; reminder delivery follows the user's explicit reminder settings and does not infer religious rulings from personal health records.
- No backend, network access, or third-party dependency was added.

## v0.6.0 personal tracking and privacy

- Added an in-section month calendar for cycle records, with distinct recorded-day and estimated-window states.
- Cycle estimates now require at least two recent, consecutive, valid start-to-start intervals. A recent irregular gap resets the estimate instead of reusing stale history; the app never invents a default 28-day prediction.
- Added a clear estimate window based on the recent recorded interval spread; estimates remain explicitly non-medical and approximate.
- Added manual entry of completed historical periods, date editing for period starts/ends, and record deletion with confirmation. New records are validated against overlapping periods and invalid date order.
- Added a qada audit trail to the encrypted personal-vault payload. Each manual increase or completion stores its date and signed balance change.
- Upgraded the encrypted personal-record codec to v2 while retaining read compatibility for v1 vault payloads. No Room schema change is needed because the records remain inside the existing encrypted vault BLOB.
- Added optional six-digit personal-area PIN lock. The verifier is an HMAC keyed by a non-exportable Android Keystore key; lockout begins after five incorrect attempts and increases progressively.
- The personal section relocks when leaving the tab or when the app goes to the background. The Compose activity is resolved through wrapped contexts so lifecycle relocking is not silently skipped. The PIN is an app access gate; the personal records continue to use independent AES-256-GCM encryption.
- Home no longer displays whether cycle tracking is active, so that private status is not exposed outside the PIN-protected section.
- Removed the unsafe shortcut that inferred qada days from period length. Users enter or complete qada days manually.
- No backend, network permission, or new third-party library was added.

## v0.5.0 adhkar and Tasbih

- A Room 1→2 migration adds favorites and customizable counters while preserving existing personal vault and daily progress data.
- Adhkar supports a local favorites list and Arabic-aware search by text, tags, category, and source reference.
- Daily adhkar records are retained instead of being deleted at the next day; a recent seven-day activity summary is shown.
- Tasbih includes five local starter counters, custom counters, editable titles and targets, increment/decrement, reset, and removal of custom counters.
- Tasbih targets are personal tracking goals and are not presented as fixed religious prescriptions.

## v0.4.0 prayer and Qibla

- Offline calculation via `com.batoulapps.adhan:adhan2:0.0.7` (MIT).
- Eleven calculation methods, Shafi/Hanafi Asr calculation, and automatic/manual high-latitude handling.
- Current device location through Android LocationManager; manual coordinates remain available offline. Location is never silently substituted with Makkah.
- Live Qibla compass using device sensors, with a digital bearing fallback when sensors are absent.

## v0.3.0 storage and privacy foundation

- Room 2.8.5 stores daily adhkar progress and an encrypted personal vault.
- Preferences DataStore 1.3.0 stores settings.
- Personal cycle records and qada balance are stored encrypted with AES-256-GCM and a non-exportable Android Keystore key.
- Android backup remains disabled.

## Build

See [`docs/BUILDING.md`](docs/BUILDING.md). CI runs unit tests, Android Lint, and a debug APK build. The manual APK workflow uploads the APK and SHA-256 checksum as an Actions artifact.

## Privacy and compatibility notes

- Location is used on-device for prayer calculations and is not sent to a server.
- If location permission is denied, the user can enter coordinates manually.
- Adhkar progress, favorites, and Tasbih counters remain on-device.
- Cycle records and qada balance are AES-GCM encrypted in Room. The optional PIN only gates access to the personal tab and is not a replacement for device security or protection against a rooted OS.
- Android backup remains disabled to avoid copying sensitive local data into an unencrypted backup.
- Core features do not require a backend or internet connection. Opening a displayed source reference may launch the browser and therefore may require internet access.
- If a device has no usable compass sensor, the digital Qibla bearing remains available.

## Quran text

Run `python3 scripts/fetch_quran.py` once before a local build (CI does it automatically). Text: Tanzil.net, CC BY 3.0, verbatim.
