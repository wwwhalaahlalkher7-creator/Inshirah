# Changelog

## 0.1.1 — Foundation and build pipeline

- Added a centralized Gradle Version Catalog.
- Updated the Android build toolchain to AGP 9.6.0, Gradle 9.9.4, and Kotlin/Compose Compiler 2.5.0.
- Set compileSdk to Android 17 API 37.0 using the minor API DSL, targetSdk 36, and minSdk 26 (Android 8.0).
- Fixed GitHub Actions SDK installation to use the published package ID `platforms;android-37.0` instead of the nonexistent `platforms;android-37`.
- Recorded the ARM32 (`armeabi-v7a`) and ARM64 (`arm64-v8a`) native ABI policy.
- Added Gradle Wrapper bootstrap support for the original archive, which did not include wrapper files; the downloaded official wrapper JAR is checksum-verified.
- Added unit tests for the local prayer calculation and Arabic adhkar search.
- Added a policy-validation script and GitHub Actions workflows for CI checks and manual debug APK builds.
- Added build documentation and repository ignore rules.

This is a foundation release. It does not yet represent a production-ready application or a signed release APK.
