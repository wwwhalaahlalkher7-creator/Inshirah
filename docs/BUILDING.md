# Building Inshirah

## Toolchain pinned for v0.7.0

| Component | Version |
|---|---:|
| Android Gradle Plugin | 9.4.1 |
| Gradle | 9.8.1 |
| Kotlin / Compose compiler plugin | 2.5.0 |
| JDK (GitHub Actions runtime) | 25 |
| Java source/target bytecode | 17 |
| Compose BOM | 2026.12.00 |
| Android compile SDK | 37.2 (Android 17 QPR2, API 37, minor 2) |
| Android Build Tools | 36.0.0 |
| Android target SDK | 36 |
| Android minimum SDK | 26 (Android 8.0) |

The previous configuration requested AGP `9.6.0`, but that stable plugin marker was not available from the configured repositories; Gradle therefore failed while resolving `com.android.application`. This project now pins AGP `9.4.1`, a published stable version, and keeps Kotlin `2.5.0` because Kotlin's published compatibility table lists AGP through `9.4.1` and Gradle through `9.8.1`. AGP 9.4 requires Gradle 9.6.0 or newer and at least JDK 17; GitHub Actions runs the build on JDK 25 while app source/target bytecode remains Java 17. The selected Gradle 9.8.1 satisfies both constraints. AGP 9.4's default Android Build Tools version is `36.0.0`.

Android 17 QPR2 API 37.2 is installed from the SDK package `platforms;android-37.2`, and the Gradle DSL pins `minorApiLevel = 2` to match it. AGP 9.4.0 or newer is required for API 37.2. This is required by the Compose 1.13.1 artifacts in BOM `2026.12.00`, whose AAR metadata requires compile SDK 37.1 or later. API 37.2 satisfies that requirement while keeping `targetSdk = 36` and `minSdk = 26`; this changes the compile-time platform, not the app’s minimum supported Android version or runtime target behavior.

Official references:

- [AGP 9.4 release notes and compatibility](https://developer.android.com/build/releases/agp-9-4-0-release-notes)
- [AGP and Gradle compatibility](https://developer.android.com/build/releases/about-agp)
- [Kotlin Gradle Plugin compatibility](https://kotlinlang.org/docs/gradle-configure-project.html)
- [Gradle 9.8.1 release checksums](https://gradle.org/release-checksums/)
- [Compose BOM setup](https://developer.android.com/develop/ui/compose/bom)
- [Compose compiler plugin migration](https://kotlinlang.org/docs/compose-compiler-migration-guide.html)
- [AndroidX Activity releases](https://developer.android.com/jetpack/androidx/releases/activity)
- [AndroidX Core releases](https://developer.android.com/jetpack/androidx/releases/core)

## CPU architecture policy

The app targets ARM 32-bit (`armeabi-v7a`) and ARM 64-bit (`arm64-v8a`). There are no x86 or x86_64 native targets. The current project does not contain native `.so` libraries; therefore the ABI filter is a forward-looking constraint for native dependencies rather than a claim that the present DEX-only APK is physically split by CPU architecture. The APK remains a single APK, not separate per-ABI downloads.

## Build locally

Once the Gradle Wrapper files have been generated and committed (or after running the bootstrap script in CI):

```bash
./gradlew --no-daemon testDebugUnitTest lintDebug assembleDebug
```

The debug APK is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## First GitHub Actions run

The original source archive did not contain the Gradle Wrapper JAR or launcher scripts. Both workflows call the bootstrap script as `bash scripts/ensure-gradle-wrapper.sh` rather than executing it directly. This is intentional: GitHub checkouts and ZIP-based uploads can record the script as mode `100644`, which otherwise causes `Permission denied` (exit code 126). The script is also marked executable for local convenience. The workflows install SDK package `platforms;android-37.2` and Build Tools `36.0.0`, install Gradle 9.8.1, generate the official Wrapper using Gradle's `wrapper` task, verify its published JAR and distribution checksums, and then build through `./gradlew`. They upload the generated wrapper files as the `inshirah-gradle-wrapper` artifact and Room schema JSON snapshots as `inshirah-room-schemas-v0.7.0`. Download that artifact and add its files to the repository root so local builds and later CI runs use the same committed wrapper.

## GitHub Actions workflows

- `Android CI`: runs on pushes, pull requests, or manual dispatch. It validates the project policy, runs unit tests, Android Lint, and a debug build.
- `Build Inshirah APK`: manual workflow (`Actions` → `Build Inshirah APK` → `Run workflow`). It runs tests and lint, builds the debug APK, calculates SHA-256, and uploads the build files as an artifact.

Before invoking Gradle, both workflows run `python3 scripts/verify_project.py` to enforce the pinned app ID, Android SDK levels, ARM ABI policy, and build-tool versions, then `python3 scripts/verify_room_v2_migration.py` to exercise the exact Room 1→2 SQL against a populated v1 SQLite database and confirm old vault/progress rows are preserved. The v0.7.0 manual workflow produces a debug APK. Release signing and production release artifacts are intentionally deferred to the stable-release phase.

## Prayer, persistence, and privacy dependencies

| Library | Version | Purpose |
|---|---:|---|
| Room | 2.8.5 | Local database and reactive DAO flows |
| Preferences DataStore | 1.3.0 | Prayer configuration and SharedPreferences migration |
| KSP | 2.3.15 | Room code generation with Kotlin 2.5.0 |
| Adhan Kotlin | 0.0.7 | Offline prayer times and Qibla bearing (MIT) |

Room's KTX APIs are merged into `room-runtime` in the 2.8 line; the project therefore uses the runtime artifact rather than adding an empty KTX artifact. The personal vault payload is encrypted with AES-256-GCM via Android Keystore; no SQLCipher or native cryptography ABI is introduced.

## Why AGP 9 uses built-in Kotlin

AGP 9 enables built-in Kotlin support. The project therefore applies the Compose compiler plugin but does not separately apply the legacy `org.jetbrains.kotlin.android` plugin. This avoids activating two Kotlin compiler integrations in the same Android module.

## Room v2 schema and data preservation

The database schema is version 2. The explicit `MIGRATION_1_2` adds only `adhkar_favorites` and `tasbih_counters`; it does not drop or rebuild `personal_vault` or `adhkar_progress`. This preserves the encrypted personal records and prior daily adhkar counts from v0.3/v0.4. Historical adhkar progress is no longer deleted as part of opening the screen. Review the Room schema artifact after the CI build and commit generated JSON snapshots under `app/schemas/`.


## v0.7.0 local reminders

Reminder preferences are stored in Preferences DataStore. The scheduler keeps one next event in `AlarmManager`, uses exact alarms when Android grants `SCHEDULE_EXACT_ALARM`, and falls back to `setAndAllowWhileIdle` when exact access is unavailable. Android 8+ notification channels are separated by reminder category and sound/vibration combination because channel sound and vibration are immutable after channel creation. Users can further customize the channel's sound or importance in Android system settings.

The alarm receiver recalculates after boot, app replacement, wall-clock/date changes, timezone changes, and exact-alarm permission grants. Runtime notification permission is requested only from the notification settings card on Android 13+. The reminder policy does not read the private cycle-tracking vault or infer any religious ruling from cycle data.

## v0.6.0 personal data and PIN

The personal record binary payload is now format v2. It retains the same Room v2 encrypted-vault row, and the decoder remains compatible with format v1 payloads. The v2 payload adds dated qada balance changes; it does not require a SQL/Room migration. Unit tests cover both payload formats, timeline overlap rules, qada balance arithmetic, and estimate prerequisites.

The optional personal-area PIN uses a salted HMAC-SHA256 verifier with an HMAC key generated in Android Keystore. Preferences DataStore stores only the salt, verifier bytes (Base64), failure count, and lockout timestamp. The private record payload remains AES-256-GCM encrypted separately. The PIN is an application UI gate, not a claim of protection against a rooted or compromised device.
