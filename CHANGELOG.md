# Changelog

## 0.4.0

- Fixed the API 27 lint error in styles.xml.
- Smoother, RTL-correct screen transitions; tab state is preserved.
- Gradient next-prayer card, adhkar progress rings and reset, search suggestions and clear button.

## 0.3.0

- Fixed the Brush/Color type mismatch in GradientActionButton.
- Added screen transitions, card entrance, rolling countdown, press and navigation animations.
- Adhkar progress is saved for the current day, with a progress bar and haptic feedback.
- Back returns to the home tab.

## 0.2.0 — Feature-first structure and visual identity

- Reorganized the single-module application into feature-first packages: app shell, design system, bundled content, local preferences, domain prayer/search/schedule, feature screens, and notifications.
- Added the official 60/30/10 brand palette: 60% `#636363`, 30% `#000000`, and 10% gradient `#A576AD` to `#FF7BE1`.
- Replaced the previous green/gold Material theme with a consistent dark brand theme using gray canvas, black surfaces, white text, and restrained gradient accents.
- Added reusable screen, card, section-heading, accent-label, and gradient-action components; raised supporting text contrast on the gray canvas.
- Refined the app shell and navigation labels while retaining the four existing sections and their behavior.
- Made content screens vertically scrollable and improved spacing/typography for smaller displays.
- Added Arabic UI copy clarifying that the Qibla display is currently a calculated bearing, not a live sensor compass, and that current adhkar data is still awaiting source verification.
- Hardened parsing of legacy period preferences against malformed records and prevented duplicate active-period entries without changing the existing preference keys.
- Preserved the existing prayer engine, local search, alarms, SharedPreferences storage keys, Android 8 minimum, ARM32/ARM64 policy, and pinned working build toolchain.
- Added architecture documentation and updated CI policy checks for v0.2.0 and the design-system/package layout.

### Deferred intentionally

Room/DataStore migration, encryption of personal records, permanent adhkar counter persistence, live sensor compass, and new prayer calculation methods are not part of v0.2.0. They remain planned for their designated later milestones.

## 0.1.1 — Compose compile SDK metadata fix

- Updated compileSdk to Android 17 QPR2 API 37.2 because Compose 1.13.1 AAR metadata requires compile SDK 37.1 or newer.
- Updated both GitHub Actions workflows to install `platforms;android-37.2`.
- Kept `targetSdk = 36` and `minSdk = 26`.

## 0.1.1 — Foundation and build pipeline

- Added a centralized Gradle Version Catalog, pinned Android build toolchain, wrapper bootstrap, unit tests, policy validation, and GitHub Actions workflows.
- Recorded ARM32 (`armeabi-v7a`) and ARM64 (`arm64-v8a`) ABI policy.
- Added build documentation and repository ignore rules.

## 0.1.1 — CI bootstrap and dependency resolution fixes

- Invoke the wrapper bootstrap through `bash`, avoiding executable-bit dependence.
- Use the published stable AGP 9.4.1 and Gradle 9.8.1 after CI exposed an unavailable plugin marker for AGP 9.6.0.
- Align Android SDK package installation with the API 37.2 compile target.
