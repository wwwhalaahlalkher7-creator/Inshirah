# Changelog

## 0.1.1 — Compose compile SDK metadata fix

- Updated compileSdk from Android 17 API 37.0 to Android 17 QPR2 API 37.2 because Compose 1.13.1 AAR metadata requires compile SDK 37.1 or newer.
- Updated both GitHub Actions workflows to install `platforms;android-37.2`.
- Kept `targetSdk = 36` and `minSdk = 26`; no change to runtime target behavior or Android 8 support.
- Updated build metadata, policy verification, and documentation to enforce the new compile SDK level.

## 0.1.1 — Foundation and build pipeline

- Added a centralized Gradle Version Catalog.
- Pinned the Android build toolchain to the published and mutually compatible AGP 9.4.1, Gradle 9.8.1, and Kotlin/Compose Compiler 2.5.0 after CI exposed that the requested AGP 9.6.0 plugin marker was unavailable.
- Set compileSdk to Android 17 API 37.0 using the minor API DSL, targetSdk 36, and minSdk 26 (Android 8.0).
- Fixed GitHub Actions SDK installation to use the published package ID `platforms;android-37.0` instead of the nonexistent `platforms;android-37`.
- Recorded the ARM32 (`armeabi-v7a`) and ARM64 (`arm64-v8a`) native ABI policy.
- Added Gradle Wrapper bootstrap support for the original archive, which did not include wrapper files; the downloaded official wrapper JAR is checksum-verified.
- Added unit tests for the local prayer calculation and Arabic adhkar search.
- Added a policy-validation script and GitHub Actions workflows for CI checks and manual debug APK builds.
- Added build documentation and repository ignore rules.

This is a foundation release. It does not yet represent a production-ready application or a signed release APK.

## 0.1.1 — CI bootstrap permission fix

- Run `scripts/ensure-gradle-wrapper.sh` through `bash` in both GitHub Actions workflows, avoiding reliance on executable file mode.
- Preserve the executable bit in the source archive for local convenience.
- Extend `verify_project.py` to guard against reintroducing direct script execution.


## 0.1.1 — Android Gradle Plugin resolution fix

- Replaced the unavailable AGP `9.6.0` request with published stable AGP `9.4.1`.
- Aligned Gradle to `9.8.1`, the maximum fully supported Gradle version listed for Kotlin `2.5.0`, and above AGP 9.4's minimum `9.6.0`.
- Kept Kotlin/Compose Compiler `2.5.0`, whose published compatibility table includes AGP `9.4.1`.
- Kept Android 17 API `37.0` compile target and changed Android Build Tools to `36.0.0`, the AGP 9.4 default.
- Updated Wrapper distribution and Wrapper JAR checksums, CI SDK packages, version-policy checks, build metadata, and documentation.
