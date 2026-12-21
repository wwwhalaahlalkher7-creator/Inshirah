# Inshirah architecture — v0.9.2

The app remains a single Android module with feature-first packages. The previous personal tracking section has been removed from the user-facing application. The old encrypted vault is retained only as opaque legacy data so upgrades do not silently erase existing user records.

```text
com.inshirah.app
├── app/                         # App shell, navigation drawer, and bottom navigation
├── core/
│   ├── designsystem/            # Approved graphite/black/violet-pink palette and UI
│   ├── location/                # Android LocationManager provider and location sync
│   └── security/                # AES-GCM cipher used only by legacy-data migration
├── data/
│   ├── content/                 # Reviewed adhkar content
│   ├── local/                   # Room entities, DAO, database
│   ├── migration/               # One-time legacy data migration
│   ├── preferences/             # Preferences DataStore settings
│   ├── quran/                   # Validated local Quran text/page assets and audio repository
│   └── repository/              # Adhkar progress/favorites and Tasbih repositories
├── domain/
│   ├── prayer/                  # Adhan Kotlin calculation adapter and models
│   ├── quran/                   # Quran models and local verse search
│   ├── schedule/                # Local timetable and reminder rules
│   ├── search/                  # Shared Arabic normalization and local search intents
│   └── tasbih/                  # Counter validation and arithmetic
├── features/
│   ├── adhkar/                  # Adhkar, favorites, daily progress, Tasbih
│   ├── home/                    # Daily summary and section shortcuts
│   ├── prayer/                  # Prayer settings, reminders, and live Qibla compass
│   ├── quran/                   # Mushaf index/reader, audio library, bookmarks, and resume
│   │   └── playback/            # Media3 player service, media session, notification controls
│   ├── search/                  # Local search across Quran, adhkar, and prayer times
│   └── settings/                # App and calculation settings
└── notifications/               # AlarmManager, channels, and system-event receiver
```

## Quran reader and source integrity

- The installed app reads `quran.json` from `assets`; the Quran text is never fetched at runtime. The bundled asset also carries the per-ayah Madani 604-page mapping.
- The app declares `INTERNET` only for explicit reader search/download actions in the Quran audio library. It never streams audio. Completed audio is stored under app-private `filesDir/quran_audio` and played from local file URIs.
- The source-build script downloads the Tanzil `quran-simple` edition through AlQuran Cloud, pins the expected endpoint/edition, validates the 114-surah / 6,236-ayah counts, preserves verse text verbatim, and embeds the complete Tanzil attribution and terms notice.
- `QuranAssetLoader` validates the source endpoint, edition, full notice, all 114 surahs, all 6,236 ayahs, and non-empty verse text when loading the local asset.
- The Quran index shows a clickable link to Tanzil.net so users can follow the original text source and updates.
- `QuranSearch` runs on a background dispatcher in the UI, returns surah/ayah references, and never modifies the displayed Quran text.
- Reading position, font size, and verse bookmarks are stored locally in app-private preferences. Bookmarks are addressed by stable `surah:ayah` keys.
- Media3's `MediaSessionService` owns background playback and the system notification/lock-screen controls. The service continues only while the platform regards playback as active; explicit stop ends the session.

## Local search

- `ArabicTextNormalizer` is shared by adhkar and Quran search. It removes tashkeel/tatweel and normalizes common Arabic letter forms and Arabic-Indic digits only in temporary search keys.
- `SmartSearch` searches adhkar text, tags, category, and source references.
- `PrayerQueryParser` only handles explicit timetable requests: next prayer, the day's prayer timetable, or the next occurrence of a named prayer.
- Prayer lookup uses prayer-only schedule methods; it does not confuse sunrise or adhkar reminder events with a prayer.
- The search UI is deterministic local retrieval, not a generative AI assistant and not a source of religious rulings.

## Prayer calculation

- Uses `com.batoulapps.adhan:adhan2:0.0.7` (MIT) locally; no prayer-time API or network request is needed.
- Calculation methods are mapped to the library's named presets, including MWL, Egypt, Karachi, Umm al-Qura, Dubai, Moonsighting Committee, ISNA, Kuwait, Qatar, Singapore, and Turkey.
- Asr madhab is configurable (Shafi/Hanafi), and high-latitude handling can be automatic or explicitly selected.
- The engine returns UTC instants for the selected local civil date; the adapter stores epoch milliseconds unchanged and renders them in the device time zone.
- A saved location is required. Fresh installs do not silently calculate for Makkah; users may grant location permission. Location is processed locally.

## Qibla compass

- Bearing is calculated by Adhan's Qibla implementation.
- Live heading uses Android's rotation-vector sensor when available, otherwise the accelerometer + magnetic-field pair; `GeomagneticField` corrects magnetic heading to true north.
- Sensor listeners run only while the Prayer screen is visible and the activity is resumed, and are unregistered when not needed.
- If the device has no compatible sensors, the digital bearing remains available.

## Storage ownership

- Preferences DataStore owns coordinates, location label, calculation method, Asr madhab, high-latitude policy, and independent reminder switches. Legacy sound/vibration preference keys are retained for migration compatibility but are no longer exposed or used by reminder channels.
- Room v2 owns daily adhkar progress, adhkar favorites, Tasbih counters, migration markers, and the legacy encrypted-vault row.
- The legacy vault is no longer read by active features. Existing encrypted rows are kept opaque and untouched during upgrades; the old personal section is not reachable in navigation or search.
- Android backup remains disabled.

## Local notifications

- `Schedule.eventsFor` is the complete timetable source. `Schedule.remindersFor` filters reminder events using independent user settings and never treats sunrise as a notification.
- `Alarms` keeps only the next enabled event in `AlarmManager`. A queued stale alarm is checked against current settings before delivery.
- Prayer and adhkar have separate fixed-default notification channels and distinct bundled sound/vibration profiles. Android still allows the user to override channel settings at OS level; an app cannot lock those controls.
- Coarse-location and Android 13+ notification permissions are requested on first launch through normal OS consent dialogs. On Android 12+, first launch or first upgrade explains and offers the system Alarms & reminders special-access page. Exact alarms use `setExactAndAllowWhileIdle`; if the user declines, the app retains `setAndAllowWhileIdle` as an explicitly less-timely fallback.
- The receiver recalculates on boot, package replacement, wall-clock date/time changes, timezone changes, and exact-alarm permission grants.

## Compatibility contract

- Minimum Android: API 26 (Android 8.0).
- Target SDK: 36.
- Compile SDK: Android 17 API 37.2.
- Native ABI policy: `armeabi-v7a`, `arm64-v8a` only.
- Approved brand palette: 60% `#636363`, 30% `#000000`, 10% `#A576AD` → `#FF7BE1`.
