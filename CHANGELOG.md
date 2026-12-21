## 0.13.0

- Quran screen transitions, preserved index scroll, press feedback on surah rows.

## 0.12.1

- Restored the original colors (slightly deeper gray); basmala is no longer part of verse 1 outside Al-Fatiha.

## 0.12.0

- Uthmani mushaf pages with Quran font; basmala and surah-name duplication fixed; richer index; new colors; default adhan slot.

## 0.11.0

- Audio ships separately (imported once); stable release signing.

## 0.10.0

- Offline only; Al-Zain khatma imported from ZIP; full adhan from a user file; R8 release build; OGG sounds.

## 0.9.4 — Media3 opt-in Lint configuration fix

- Configured Android Lint to recognize `androidx.media3.common.util.UnstableApi` as an intentionally opted-in annotation, using the official `UnsafeOptInUsageError` `opt-in` setting.
- This prevents the opt-in requirement from propagating through Compose navigation and every caller of the Quran screen; it does not suppress unrelated Lint issues.
- Bumped the app to version code 19. No runtime behavior, dependency, permission, or database migration changed.

## 0.9.3 — Media3 opt-in propagation fix

- Marked the top-level `InshirahApp` composable with Media3 `@UnstableApi`, because it invokes `QuranScreen` declarations that expose Media3's unstable API marker.
- This covers both Quran navigation entry points (reader and saved verses) and resolves the remaining Lint opt-in errors at the call site.
- No runtime behavior, dependency, permission, or database migration changed.

## 0.9.2 — Media3 Lint opt-in hotfix

- Replaced ineffective Kotlin `@OptIn(UnstableApi::class)` usage with the direct Media3 `@UnstableApi` annotation on each declaration that uses Media3 APIs.
- Kept Compose experimental opt-ins separate from the Media3 annotation.
- Added source-policy checks so CI catches this exact Lint regression before Gradle Lint.
- Bumped the app to version code 17; no runtime behavior, dependency, permission, or data migration changed.

## 0.9.1 — Kotlin build fixes and on-time reminders

- Fixed Compose compilation: imported `sp`, removed invalid direct `weight` imports, and replaced unavailable extended Pause/Stop icons with lightweight locally drawn controls (no extended icon dependency).
- Added a first-launch / first-upgrade explanation and system settings hand-off for Android exact-alarm access, which Android 14+ does not pre-grant to most newly installed apps targeting Android 13+.
- Recompute local reminder alarms when returning from system settings and after startup permission handling.
- Clarified that without exact-alarm access Android may defer prayer and adhkar reminders; the app retains a graceful inexact fallback.
- No new runtime library, backend, audio stream, or Room migration.

## 0.9.0 — Offline Quran audio and Mushaf reader

- Added an offline-only Quran audio library with default reciters Ayman Rushdy Swaid, Alzain Muhammad Ahmad, and Abdulrahman Al-Sudais; additional readers can be searched and selected explicitly.
- Audio is never streamed. The user explicitly initiates reader lookup/download; completed surah files are kept in app-private storage and playback uses only local file URIs.
- Added download progress, cancellation, partial-download recovery, space checks, MP3 64 kbps preference when available, and optional local ayah timing data.
- Added AndroidX Media3 ExoPlayer + MediaSessionService for background playback, system media controls, next/previous, and stop.
- Redesigned the Quran surah index and reading surface with a parchment-style Madani Mushaf layout and locally bundled 604-page mappings; audio timing highlights the current ayah and scrolls to its page.
- Added first-launch Android permission requests for coarse location and Android 13+ notifications, using OS consent dialogs.
- Replaced app-level sound/vibration toggles with fixed prayer/adhkar notification defaults and separate channels. The prayer channel currently uses the existing bundled chime pending a rights-cleared Haram Adhan audio file.
- Added `INTERNET` solely for explicit reciter catalogue access and user-requested audio downloads; no runtime streaming path was added. The APK contains no recitation audio files.
- No backend, analytics, paid service, or Room schema migration was added.

# Changelog

## 0.8.0 — Quran reader and local search

- Promoted the Quran section as the replacement for the removed personal tracking section; no cycle or qada screen is present in the current app navigation.
- Added a validated local Quran asset loader for the complete 114-surah / 6,236-ayah Tanzil `quran-simple` text.
- Hardened the Quran build-time fetcher with an exact edition/source check, retries, atomic output, the complete Tanzil copyright/terms notice, and SHA-256 reporting; added a separate asset verifier before Gradle.
- Added a visible in-app link to Tanzil.net to satisfy the source-attribution and update-tracking terms.
- Added surah and verse-text search, verse references, bookmarks, a saved-verses drawer destination, reading-position resume, and adjustable font size.
- Added a Quran shortcut to the Home screen.
- Expanded Arabic-aware local search to cover Quran verses and adhkar fields including category, tags, and source references.
- Added explicit prayer-query parsing for next prayer, today's timetable, and named prayer time; named lookups can resolve to the next day after today's time has passed. Generic remaining-time questions (for example, “كم باقي على الصلاة؟”) resolve to the next prayer.
- Shared Arabic normalization between search systems, including diacritics/tatweel removal, common Arabic letter variants, and Arabic-Indic digits. Normalization affects search only, never displayed Quran text.
- Preserved the prior encrypted personal-vault record as opaque legacy data to avoid silently destroying existing user data; the removed personal tracking workflows are not used by current screens or prayer scheduling.
- Restored the approved graphite/black/violet-pink 60/30/10 palette: `#636363`, `#000000`, and `#A576AD` → `#FF7BE1`.
- No new runtime dependency, backend, or Android permission was added.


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
