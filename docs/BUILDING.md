# Building Inshirah v0.9.1

## Pinned toolchain

| Component | Version |
|---|---:|
| Android Gradle Plugin | 9.4.1 |
| Gradle | 9.8.1 |
| Kotlin / Compose compiler plugin | 2.5.0 |
| JDK (GitHub Actions runtime) | 25 |
| Java source/target bytecode | 17 |
| Compose BOM | 2026.12.00 |
| Android compile SDK | 37.2 (Android 17 QPR2) |
| Android Build Tools | 36.0.0 |
| Android target SDK | 36 |
| Android minimum SDK | 26 (Android 8.0) |

AGP 9.4.1 is pinned as a published stable plugin version. The project uses AGP's built-in Kotlin support; it applies the Compose compiler plugin without the legacy Kotlin Android plugin. The Gradle Wrapper uses 9.8.1 and verifies the published distribution checksum.

Official references:

- [AGP 9.4 release notes and compatibility](https://developer.android.com/build/releases/agp-9-4-0-release-notes)
- [AGP and Gradle compatibility](https://developer.android.com/build/releases/about-agp)
- [Kotlin Gradle Plugin compatibility](https://kotlinlang.org/docs/gradle-configure-project.html)
- [Gradle 9.8.1 release checksums](https://gradle.org/release-checksums/)
- [Compose BOM setup](https://developer.android.com/develop/ui/compose/bom)

## CPU architecture policy

The app targets ARM 32-bit (`armeabi-v7a`) and ARM 64-bit (`arm64-v8a`) only. There are no x86 or x86_64 native targets. The current source has no native `.so` libraries, so ABI filters apply to native dependencies if introduced later. The distribution remains one APK, not separate ABI APKs.

## Quran asset preparation

The Quran text and Madani page mapping are fetched during source preparation and embedded in the APK. The installed app reads the asset locally. `INTERNET` is present at runtime only for explicit user-initiated reciter lookup and audio downloads; audio playback never uses a network URL. Before a local build, run:

```bash
python3 scripts/fetch_quran.py
python3 scripts/verify_quran_asset.py
```

The scripts require the exact `quran-simple` edition and source endpoint, preserve verse text verbatim, embed the complete Tanzil copyright/terms notice, verify 114 surahs / 6,236 ayahs, and print the generated asset SHA-256. The Quran screen provides a direct source link to Tanzil.net. See [`QURAN_TEXT.md`](QURAN_TEXT.md).

`app/src/main/assets/quran.json` is generated and ignored by Git. Both GitHub Actions workflows prepare and verify it before invoking Gradle.

## Build locally

Once the Gradle Wrapper files have been generated and committed (or after running the bootstrap script):

```bash
./gradlew --no-daemon testDebugUnitTest lintDebug assembleDebug
```

The debug APK is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## First GitHub Actions run

The source archive may not contain the Gradle Wrapper JAR or launcher scripts. Both workflows call `bash scripts/ensure-gradle-wrapper.sh` rather than executing it directly, so a ZIP upload with mode `100644` does not cause `Permission denied`. The workflows install `platforms;android-37.2` and Build Tools `36.0.0`, install Gradle 9.8.1, generate the official Wrapper, verify the Wrapper JAR and distribution checksums, then build through `./gradlew`. They upload the generated Wrapper files as `inshirah-gradle-wrapper` and Room schema JSON snapshots as `inshirah-room-schemas-v0.9.1`.

## GitHub Actions workflows

- `Android CI`: runs on pushes, pull requests, or manual dispatch. It validates project policy, checks the Room 1→2 migration, prepares and validates the Quran asset, runs unit tests and Android Lint, and builds a debug APK.
- `Build Inshirah APK`: manual workflow (`Actions` → `Build Inshirah APK` → `Run workflow`). It runs the same checks, builds the debug APK, calculates SHA-256, and uploads the APK, checksum, build info, generated Wrapper, and schema snapshot as artifacts.

## Dependencies

| Library | Version | Purpose |
|---|---:|---|
| Room | 2.8.5 | Local adhkar/favorites/Tasbih persistence and legacy vault compatibility |
| Preferences DataStore | 1.3.0 | Prayer and reminder settings |
| KSP | 2.3.15 | Room code generation |
| Adhan Kotlin | 0.0.7 | Offline prayer times and Qibla bearing (MIT) |
| AndroidX Media3 ExoPlayer | 1.11.1 | Local-file Quran audio playback |
| AndroidX Media3 Session | 1.11.1 | Background media session and system controls |

Quran text, search, and reading run locally. Audio is not bundled in the APK: a reader's files are downloaded only after the user's explicit choice, then played offline from app-private storage. See [`QURAN_AUDIO.md`](QURAN_AUDIO.md).

## Legacy personal-data compatibility

The former personal tracking section is removed from the current UI. The old Room `personal_vault` row is retained as opaque AES-256-GCM encrypted legacy data, and migration code is kept so existing data is not silently destroyed during updates. Current screens, search, and reminder scheduling do not read that row. Android backup remains disabled.
