# Inshirah architecture — v0.2.0

The project now uses a feature-first package layout while remaining a single Android application module. This intentionally avoids module/build complexity until the codebase needs it.

```text
com.inshirah.app
├── app/                    # App shell and bottom navigation
├── core/designsystem/      # Brand palette, Material theme, reusable UI
├── data/
│   ├── content/            # Bundled adhkar content
│   └── preferences/        # Existing SharedPreferences adapter (legacy)
├── domain/
│   ├── prayer/             # Prayer models and offline calculation engine
│   ├── schedule/           # Prayer/adhkar event schedule
│   └── search/             # Local Arabic search
├── features/
│   ├── home/               # Daily overview and prayer times
│   ├── adhkar/             # Adhkar categories and counter UI
│   ├── personal/           # Cycle and qada tracking UI
│   └── search/             # Search screen
└── notifications/          # Alarm scheduling and receiver
```

## Boundaries

- `features/*` renders UI and calls domain/data-facing APIs. It must not implement persistence formats or astronomical algorithms.
- `domain/prayer` is Android-UI-independent and can be unit tested on the JVM.
- `domain/schedule` composes prayer calculation results into local events.
- `data/preferences` preserves the v0.1.1 SharedPreferences keys to avoid losing user records. Room/DataStore migration belongs to v0.3.0.
- `core/designsystem` is the single source of truth for brand colors and reusable components.
- `notifications` owns AlarmManager and notification delivery.

## v0.2.0 scope and explicit deferrals

Included: package separation, shared design system, Arabic RTL app shell, consistent bottom navigation, vertically scrollable feature screens, and the approved 60/30/10 palette.

Deferred: Room/DataStore, encrypted personal records, persistent adhkar counters, redesigning prayer calculations, live sensor compass, and changes to alarm behavior. These belong to later version milestones.

## Compatibility contract

- Minimum Android: API 26 (Android 8.0).
- Target SDK: 36.
- Compile SDK: Android 17 API 37.2 (required by the pinned Compose artifacts).
- Native ABI filters: `armeabi-v7a`, `arm64-v8a`.
- The current code has no native `.so` dependencies; ABI filters are retained as the packaging policy for future native artifacts.
