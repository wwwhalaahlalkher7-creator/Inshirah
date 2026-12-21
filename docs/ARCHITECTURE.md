# Inshirah architecture — v0.7.0

The app remains a single Android module with feature-first packages.

```text
com.inshirah.app
├── app/                         # App shell and bottom navigation
├── core/
│   ├── designsystem/            # Brand palette and reusable UI
│   ├── location/                # Android LocationManager single-fix provider
│   └── security/                # Android Keystore AES-GCM cipher
├── data/
│   ├── content/                 # Bundled adhkar content
│   ├── local/                   # Room entities, DAO, database
│   ├── migration/               # One-time legacy data migration
│   ├── preferences/             # Preferences DataStore settings
│   ├── repository/              # Personal and adhkar progress repositories
│   └── security/                 # Personal-area PIN configuration and lockout
├── domain/
│   ├── personal/                # Personal records and binary codec
│   ├── prayer/                  # Adhan Kotlin calculation adapter and models
│   ├── schedule/                # Local event schedule
│   └── search/                  # Local Arabic search
├── features/
│   ├── prayer/                  # Prayer settings and sensor-driven Qibla compass
│   └── ...
└── notifications/               # AlarmManager, notification channels, and system-event receiver
```

## Prayer calculation

- Uses `com.batoulapps.adhan:adhan2:0.0.7` (MIT) locally; no prayer-time API or network request is needed.
- Calculation methods are mapped to the library's named presets, including MWL, Egypt, Karachi, Umm al-Qura, Dubai, Moonsighting Committee, ISNA, Kuwait, Qatar, Singapore, and Turkey.
- Asr madhab is configurable (Shafi/Hanafi).
- High-latitude handling can be automatic or explicitly selected.
- The engine returns UTC instants for the selected local civil date; the adapter stores their epoch milliseconds unchanged, and the Android formatter renders them in the device time zone exactly once, including daylight-saving transitions. The user should keep the device time zone aligned with the selected location (automatic detection is recommended).
- A saved location is required. Fresh installs do not silently calculate for Makkah; the user may grant location permission or enter coordinates manually. For polar dates with no sunrise or sunset, this engine cannot invent those solar events; use a locally approved timetable where applicable. High-latitude rules adjust Fajr/Isha only when the solar events needed by the engine exist.

## Qibla compass

- Bearing is calculated from true north by Adhan's Qibla implementation.
- Live heading uses Android's rotation-vector sensor when available, otherwise the accelerometer + magnetic-field pair; `GeomagneticField` corrects magnetic heading to true north for the selected location.
- Sensor listeners run only while the Prayer screen is visible and the activity is resumed, refresh when the selected location changes, and are unregistered on pause or when leaving the screen.
- If the device has no compatible sensors, the exact digital bearing remains available.

## Storage ownership

- Preferences DataStore owns coordinates, location label, calculation method, Asr madhab, high-latitude policy, independent prayer/adhkar reminder switches, and sound/vibration preferences.
- Room owns daily adhkar progress and an encrypted personal-vault row.
- Menstrual-cycle dates and qada balance remain AES-256-GCM encrypted using Android Keystore.
- Existing `lat`, `lon`, and `method` migration keys retain their old names and values; additional settings are additive.
- Android backup remains disabled.

## Compatibility contract

- Minimum Android: API 26 (Android 8.0).
- Target SDK: 36.
- Compile SDK: Android 17 API 37.2.
- Native ABI policy: `armeabi-v7a`, `arm64-v8a` only.


## Adhkar and Tasbih (v0.5.0)

- `AdhkarProgressRepository` stores per-day counts and exposes a recent activity summary. Historical rows are retained; opening the screen does not purge prior dates.
- `AdhkarFavoritesRepository` stores favorite dhikr IDs in Room. IDs remain stable in `AdhkarData`.
- `TasbihCounterRepository` stores built-in and user-created counters in Room. Counter increments/decrements are SQL updates, so taps are serialized at the database layer and remain persistent.
- `TasbihCounterRules` validates names/targets and provides arithmetic used by unit tests. Targets are personal tracking goals, not religious prescriptions.
- Room schema v2 is reached through the explicit 1→2 migration. Existing tables are left intact.


## Personal tracking and privacy (v0.6.0)

- The existing Room `personal_vault` BLOB remains the only persistence row for cycle and qada records. Payloads are encrypted with AES-256-GCM before insertion; the new binary codec v2 includes a dated qada-change log and continues to decode v1 payloads. No Room schema migration is required.
- Cycle entries support dated historical records, corrections, deletion, and overlap validation. The calendar derives actual recorded dates from the encrypted history. Estimates are shown only after at least two recent consecutive valid start-to-start intervals; an irregular gap resets the recent sample. Estimates are displayed as a window rather than a precise prediction.
- Qada increases and completions are explicit user actions. Cycle length is never automatically interpreted as an amount of qada.
- `PersonalLockRepository` stores a salted HMAC verifier in Preferences DataStore. The HMAC key is generated inside Android Keystore and is non-exportable. Failed attempts are rate-limited with progressive delays after five failures.
- The PIN is a local UI access gate for the personal tab; AES-GCM continues to protect the records at rest. PIN setup is disabled once a PIN exists; change and disable operations verify the current PIN and are serialized. The screen relocks on tab disposal and activity `ON_STOP`, resolving the host activity through wrapped Compose contexts. This gate does not claim to protect a rooted/compromised OS or replace the device lock screen.
- The Home screen does not read or display cycle-active state. The notification scheduler does not read the personal vault or suppress prayer reminders based on cycle records; reminder delivery follows the user's explicit settings.


## Local notification lifecycle (v0.7.0)

- `Schedule.eventsFor` remains the complete timetable source for UI. `Schedule.remindersFor` filters that timetable using the user's independent reminder switches and never treats sunrise as a notification.
- `Alarms` stores only the next enabled event in `AlarmManager`. When it fires, the receiver checks the current setting again (so a stale queued alarm cannot bypass a switch that was turned off), posts the notification if permitted, then calculates the next event.
- Prayer reminders and adhkar reminders have separate notification channels. Each category has sound/vibration channel variants because Android does not allow an app to change an existing channel's sound or vibration configuration after creation. The default notification ringtone is used unless the user changes the channel in Android settings.
- `POST_NOTIFICATIONS` is requested from the reminder settings card only on Android 13+. `SCHEDULE_EXACT_ALARM` special access can be opened from the same card on Android 12+; without it, the scheduler uses `setAndAllowWhileIdle`, which may be delayed by the OS.
- The receiver recalculates on boot, package replacement, wall-clock date/time changes, timezone changes, and exact-alarm permission grants. No backend, network request, WorkManager dependency, or extra third-party library is required.
- Morning adhkar are scheduled 30 minutes after Fajr, evening adhkar 30 minutes after Asr, and sleep adhkar 60 minutes after Isha. Their individual notifications can be switched off independently.
