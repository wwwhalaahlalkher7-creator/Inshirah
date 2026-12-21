# إنشراح — Inshirah

تطبيق Android أصلي لمواقيت الصلاة والأذكار والمتابعة الشخصية، مع أولوية العمل دون اتصال واحترام خصوصية المستخدم.

## Current development release

- Version: `0.5.1` (version code `9`)
- Application ID: `com.inshirah.app`
- Kotlin + Jetpack Compose
- Single-module, feature-first architecture
- Minimum Android: 8.0 (API 26)
- Target SDK: 36
- Compile SDK: Android 17 API 37.2
- Native ABI policy: ARM32 `armeabi-v7a` + ARM64 `arm64-v8a`

## Brand identity

- 60% gray: `#636363`
- 30% black: `#000000`
- 10% accent gradient: `#A576AD` → `#FF7BE1`

## v0.5.0 adhkar and Tasbih

- A Room 1→2 migration adds favorites and customizable counters while preserving existing personal vault and daily progress data.
- Adhkar now supports a local favorites list and Arabic-aware search by text, tags, category, and source.
- The current 15-entry starter collection shows source references; new entries are held back until their wording and repetitions are checked.
- Daily adhkar records are retained instead of being deleted at the next day; a recent seven-day activity summary is shown.
- Tasbih includes five local starter counters, custom counters, editable titles and targets, increment/decrement, reset, and removal of custom counters.
- Tasbih targets are personal tracking goals and are not presented as fixed religious prescriptions.
- No new external libraries, permissions, backend, or network requirement were added.

## v0.4.0 prayer and Qibla

- Offline calculation via `com.batoulapps.adhan:adhan2:0.0.7` (MIT).
- Eleven calculation methods, Shafi/Hanafi Asr calculation, and automatic/manual high-latitude handling.
- Current device location through Android LocationManager; manual coordinates remain available offline. Location is never silently substituted with Makkah.
- Live Qibla compass using device sensors, with a digital bearing fallback when sensors are absent.

## v0.3.0 storage and privacy

- Room 2.8.5 stores daily adhkar progress and an encrypted personal vault.
- Preferences DataStore 1.3.0 stores settings.
- Personal cycle records and qada balance are stored encrypted with AES-256-GCM and a non-exportable Android Keystore key.
- Android backup remains disabled.

## Build

See [`docs/BUILDING.md`](docs/BUILDING.md). CI runs unit tests, Android Lint, and a debug APK build. The manual APK workflow uploads the APK and SHA-256 checksum as an Actions artifact.

## Privacy and compatibility notes

- Location is used on-device for prayer calculations and is not sent to a server.
- If location permission is denied, the user can enter coordinates manually.
- All adhkar progress, favorites, and Tasbih counters remain on-device.
- The recent history is retained in Room; it is not automatically purged on a new day.
- Core features do not require a backend or internet connection. Opening a displayed source reference may launch the browser and therefore may require internet access.
- If a device has no usable compass sensor, the digital Qibla bearing remains available.
