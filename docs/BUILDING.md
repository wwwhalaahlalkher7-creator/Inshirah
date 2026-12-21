# Building Inshirah

## Toolchain pinned for v0.1.1

| Component | Version |
|---|---:|
| Android Gradle Plugin | 9.6.0 |
| Gradle | 9.9.4 |
| Kotlin / Compose compiler plugin | 2.5.0 |
| JDK | 17 |
| Compose BOM | 2026.12.00 |
| Android compile SDK | 37.0 (API 37, minor 0) |
| Android target SDK | 36 |
| Android minimum SDK | 26 (Android 8.0) |

AGP 9.6 requires Gradle 9.9.3 or newer and JDK 17. Compose BOM 2026.12.00 is used to keep Compose library versions aligned. The Compose 1.13 line requires compile SDK 37.0.

Android SDK Manager publishes the Android 17 platform package as `platforms;android-37.0` (not `platforms;android-37`). The Gradle `compileSdk` block pins `minorApiLevel = 0` to match that exact package.

Official references:

- [AGP 9.6.0 release notes and compatibility](https://developer.android.com/build/releases/agp-9-6-0-release-notes)
- [Gradle 9.9.4 release checksums](https://gradle.org/release-checksums/)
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

The original source archive did not contain the Gradle Wrapper JAR or launcher scripts. Both workflows call the bootstrap script as `bash scripts/ensure-gradle-wrapper.sh` rather than executing it directly. This is intentional: GitHub checkouts and ZIP-based uploads can record the script as mode `100644`, which otherwise causes `Permission denied` (exit code 126). The script is also marked executable for local convenience. The workflows install Android SDK package `platforms;android-37.0` and Build Tools `37.0.0`, install Gradle 9.9.4, generate the official Wrapper using Gradle's `wrapper` task, and then build through `./gradlew`. They upload the generated wrapper files as the `inshirah-gradle-wrapper` artifact. Download that artifact and add its files to the repository root so local builds and later CI runs use the same committed wrapper.

## GitHub Actions workflows

- `Android CI`: runs on pushes, pull requests, or manual dispatch. It validates the project policy, runs unit tests, Android Lint, and a debug build.
- `Build Inshirah APK`: manual workflow (`Actions` → `Build Inshirah APK` → `Run workflow`). It runs tests and lint, builds the debug APK, calculates SHA-256, and uploads the build files as an artifact.

Before invoking Gradle, both workflows run `python3 scripts/verify_project.py` to enforce the pinned app ID, Android SDK levels, ARM ABI policy, and build-tool versions. The v0.1.1 manual workflow produces a debug APK. Release signing and production release artifacts are intentionally deferred to the stable-release phase.

## Why AGP 9 uses built-in Kotlin

AGP 9 enables built-in Kotlin support. The project therefore applies the Compose compiler plugin but does not separately apply the legacy `org.jetbrains.kotlin.android` plugin. This avoids activating two Kotlin compiler integrations in the same Android module.
