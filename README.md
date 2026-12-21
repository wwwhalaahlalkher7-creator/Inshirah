# إنشراح — Inshirah

تطبيق Android أصلي للصلاة والقبلة والأذكار والقرآن الكريم، يعمل محلياً. لا يوجد بث صوتي؛ اتصال الشبكة لا يُستخدم إلا عند طلب المستخدم البحث عن قارئ أو تنزيل تلاوته، ثم يُشغّل الصوت من الملفات المحفوظة على الجهاز.

## Current development release

- Version: `0.9.3` (version code `18`)
- Application ID: `com.inshirah.app`
- Kotlin + Jetpack Compose
- Single-module, feature-first architecture
- Minimum Android: 8.0 (API 26)
- Target SDK: 36
- Compile SDK: Android 17 API 37.2
- Native ABI policy: ARM32 `armeabi-v7a` + ARM64 `arm64-v8a`

## Brand identity

- 60% graphite: `#636363`
- 30% black: `#000000`
- 10% violet-to-pink accent gradient: `#A576AD` → `#FF7BE1`

## v0.9.3 — Media3 opt-in propagation fix

- Marked the app-level composable that hosts Quran navigation with Media3 `@UnstableApi`, covering both QuranScreen call sites.
- No runtime behavior, dependency, permission, or database change.

## v0.9.2 — Media3 Lint opt-in hotfix

- Applied the Media3 `@UnstableApi` annotation directly to Media3-using declarations so Android Lint recognizes the opt-in.
- Preserved Compose-only Kotlin `@OptIn` annotations separately.
- No dependency, runtime behavior, permission, or database change.

## v0.9.2 — Build and reminder timing hotfix

- Fixed Kotlin/Compose compile blockers without adding an extended icon library.
- On first launch or first upgrade, explains and offers the Android Alarms & reminders special-access page when exact alarm access is unavailable. This is required for the closest-to-on-time prayer notifications on Android 12+; if declined, Android's inexact fallback can be delayed.
- Reschedules reminders after returning from Android settings.

## v0.9.0 — Offline Quran audio and Mushaf reader

- Added a local audio library with three default reciters: Ayman Rushdy Swaid, Alzain Muhammad Ahmad, and Abdulrahman Al-Sudais.
- Added explicit reader discovery and user-initiated downloads only. Audio is never streamed; playback reads app-private local files and remains available offline after download.
- Added resumable per-surah download storage, progress, cancellation, size estimates, low-bitrate MP3 preference, and optional ayah timing sidecars.
- Added a Media3 media-session foreground service with lock-screen/notification transport controls and a stop action; active playback can continue after the app is dismissed from Recents.
- Redesigned the Quran index and reader around the Madani Mushaf's 604-page map, with inline verses, paper-like pages, active-ayah emphasis, and automatic page navigation from timing metadata.
- Requests location and Android 13+ notification permissions early on first launch, using Android's own consent dialogs.
- Replaced in-app sound/vibration preferences with fixed app defaults and separate prayer/adhkar notification channels. A rights-cleared Haram Adhan recording is still required before the prayer chime can be replaced.
- Added only the AndroidX Media3 playback dependencies; no audio files are bundled in the APK.

## v0.8.0 — Quran and local search

- The Quran is a first-class main-navigation section. The former "لكِ" personal tracking section is not present in current navigation or screens.
- Added local Quran reading from the APK asset: all 114 surahs and 6,236 ayahs are validated before packaging.
- Added Arabic-aware search by surah name/number and verse text, with surah/ayah references in results.
- Added verse bookmarks, a saved-verses drawer destination, last-reading-position resume, and adjustable reading text size.
- Added a Quran shortcut on the Home screen.
- Expanded local search to look across Quran verses, adhkar text/tags/categories/source references, and actual prayer timetable requests.
- Prayer queries now distinguish the next prayer, today's prayer timetable, and the next occurrence of a named prayer; sunrise and adhkar reminders are not reported as prayers.
- Arabic search normalization removes diacritics and tatweel and normalizes common Alef/Ya/Hamza forms and Arabic-Indic digits without changing displayed religious text.
- Quran text is prepared during source build and packaged into the APK. The installed app reads it from local assets and does not request network access. The full Tanzil copyright/terms notice is embedded, and the Quran screen links directly to Tanzil.net.
- The old encrypted personal-vault data is preserved as opaque legacy data to avoid silently destroying existing user records; no personal tracking section, screen, or new personal-tracking workflow is exposed in this release.
- No new runtime dependency, backend, or Android permission was added.

## Existing features retained

- Offline prayer-time calculation with eleven calculation presets, Shafi/Hanafi Asr, high-latitude options, and a sensor-driven Qibla compass with a digital fallback.
- Location selection through Android LocationManager, with manual coordinates available when needed.
- Adhkar categories, source references, Arabic-aware search, favorites, daily progress history, and customizable Tasbih counters.
- Prayer and adhkar reminders with distinct default notification sounds, first-run exact-alarm access guidance, exact scheduling when authorized, and date/time/timezone rescheduling.
- The approved 60/30/10 palette and feature-first Compose UI.

## Build

See [`docs/BUILDING.md`](docs/BUILDING.md). CI runs policy checks, the Room migration smoke test, Quran asset preparation and verification, unit tests, Android Lint, and a debug APK build. The manual APK workflow uploads the APK, build info, and SHA-256 checksum as a GitHub Actions artifact.

### Quran text preparation

The Quran text is not fetched by the installed application. For a local source build, run:

```bash
python3 scripts/fetch_quran.py
python3 scripts/verify_quran_asset.py
```

The generated `app/src/main/assets/quran.json` is included in the APK and ignored by Git to avoid duplicating the licensed text in the source archive. It includes the Madani 604-page mapping alongside the unchanged verse text. GitHub Actions performs these two steps automatically before Gradle.

## Privacy and compatibility

- `INTERNET` is declared only to support an explicit user action in the Quran audio library (catalogue lookup or audio download). No audio stream is played. Prayer times, Qibla bearing, adhkar, Quran text/search, bookmarks, and local search work on-device.
- Downloaded audio is stored in app-private storage; this does not require broad external-storage permissions. Audio playback uses only local files.
- Location is used locally for prayer calculations and is not sent to a server.
- Adhkar progress, favorites, Tasbih counters, Quran bookmarks, and reading position remain on-device.
- The old encrypted personal-vault record is retained only for update compatibility and is not surfaced in the UI. It is not read by prayer scheduling, Quran, or search.
- Android backup remains disabled.
- Minimum supported Android is 8.0 (API 26). Target ABIs are ARM32 and ARM64 only.
- If a device has no usable compass sensor, the digital Qibla bearing remains available.
