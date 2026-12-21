# إنشراح — Inshirah

تطبيق Android أصلي يساعد على متابعة مواقيت الصلاة والأذكار وبعض أدوات المتابعة الشخصية، مع أولوية للعمل دون اتصال واحترام خصوصية المستخدم.

## Current development version

- Version: `0.2.0` (version code `3`)
- Application ID: `com.inshirah.app`
- Language/UI: Kotlin + Jetpack Compose
- Architecture: single-module, feature-first packages
- Minimum Android: 8.0 (API 26)
- Target SDK: 36
- Compile SDK: Android 17 API 37.2
- Native ABI policy: ARM32 `armeabi-v7a` + ARM64 `arm64-v8a`

## Brand identity

- 60% gray: `#636363`
- 30% black: `#000000`
- 10% accent gradient: `#A576AD` → `#FF7BE1`

All brand colors are centralized in `core/designsystem/BrandPalette.kt`.

## Project layout

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the package map and ownership boundaries.

## Build

See [`docs/BUILDING.md`](docs/BUILDING.md). The repository's CI workflow runs unit tests, Android Lint, and a debug APK build. The manual APK workflow uploads the APK, SHA-256 checksum, and build metadata as an Actions artifact.

## Important current limitations

- Existing personal tracking data still uses the v0.1.1 SharedPreferences keys. Storage migration and encryption are scheduled for v0.3.0.
- Adhkar counter progress is currently screen-memory state and is not persistent yet.
- The Qibla screen currently presents a calculated bearing, not a sensor-driven compass.
- Bundled adhkar wording and counts require source verification before a public stable release.
- Prayer-calculation accuracy and extreme-latitude handling still need dedicated validation before v1.0.0.
- The app does not require a backend for its core current functions.
