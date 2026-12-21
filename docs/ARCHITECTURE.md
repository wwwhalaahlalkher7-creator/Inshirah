# Inshirah architecture — v0.5.0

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
│   └── repository/              # Personal and adhkar progress repositories
├── domain/
│   ├── personal/                # Personal records and binary codec
│   ├── prayer/                  # Adhan Kotlin calculation adapter and models
│   ├── schedule/                # Local event schedule
│   └── search/                  # Local Arabic search
├── features/
│   ├── prayer/                  # Prayer settings and sensor-driven Qibla compass
│   └── ...
└── notifications/               # AlarmManager and receiver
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

- Preferences DataStore owns coordinates, location label, calculation method, Asr madhab, and high-latitude policy.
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
