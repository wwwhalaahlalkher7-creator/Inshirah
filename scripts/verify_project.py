#!/usr/bin/env python3
"""Validate Inshirah v0.2.0 project policy before invoking Gradle."""
from __future__ import annotations
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

def read(relative: str) -> str:
    path = ROOT / relative
    if not path.is_file():
        raise RuntimeError(f"Required file is missing: {relative}")
    return path.read_text(encoding="utf-8")

def require(condition: bool, message: str) -> None:
    if not condition:
        raise RuntimeError(message)

def main() -> int:
    app = read("app/build.gradle.kts")
    props = read("gradle.properties")
    wrapper = read("gradle/wrapper/gradle-wrapper.properties")
    catalog = read("gradle/libs.versions.toml")
    ci = read(".github/workflows/android-ci.yml")
    build = read(".github/workflows/build-apk.yml")
    bootstrap = read("scripts/ensure-gradle-wrapper.sh")
    palette = read("app/src/main/java/com/inshirah/app/core/designsystem/BrandPalette.kt")
    theme = read("app/src/main/java/com/inshirah/app/core/designsystem/InshirahTheme.kt")

    require('namespace = "com.inshirah.app"' in app, "Android namespace changed unexpectedly")
    require('applicationId = "com.inshirah.app"' in app, "Application ID changed unexpectedly")
    require(re.search(r"\bminSdk\s*=\s*26\b", app) is not None, "minSdk must remain 26 (Android 8.0)")
    require(re.search(r"minorApiLevel\s*=\s*2", app) is not None and "release(37)" in app,
            "compileSdk must remain Android API 37.2")
    require(re.search(r"\btargetSdk\s*=\s*36\b", app) is not None, "targetSdk must remain 36")
    require('"armeabi-v7a"' in app and '"arm64-v8a"' in app, "ARM32 and ARM64 must both be enabled")
    require('"x86"' not in app and '"x86_64"' not in app, "Intel ABIs are not part of the target policy")

    version_name = re.search(r"^appVersionName=(.+)$", props, re.MULTILINE)
    version_code = re.search(r"^appVersionCode=(\d+)$", props, re.MULTILINE)
    require(version_name is not None and version_name.group(1).strip() == "0.4.0", "Expected appVersionName=0.4.0")
    require(version_code is not None and int(version_code.group(1)) == 5, "Expected appVersionCode=5")

    distribution = re.search(r"^distributionUrl=.*gradle-([0-9.]+)-bin\.zip$", wrapper, re.MULTILINE)
    require(distribution is not None and distribution.group(1) == "9.8.1", "Gradle Wrapper must use 9.8.1")
    require(re.search(r"^distributionSha256Sum=[0-9a-f]{64}$", wrapper, re.MULTILINE) is not None,
            "Gradle distribution SHA-256 must be configured")
    require('agp = "9.4.1"' in catalog, "Expected Android Gradle Plugin 9.4.1")
    require('kotlin = "2.5.0"' in catalog, "Expected Kotlin 2.5.0")

    for name, workflow in (("Android CI", ci), ("Build APK", build)):
        require('run: bash scripts/ensure-gradle-wrapper.sh' in workflow,
                f"{name} must invoke wrapper bootstrap through bash")
        require('run: ./scripts/ensure-gradle-wrapper.sh' not in workflow,
                f"{name} must not rely on the bootstrap script executable bit")

    require("chmod +x gradlew" in bootstrap, "Wrapper bootstrap must make gradlew executable")
    for path in (
        "app/src/main/java/com/inshirah/app/app/InshirahApp.kt",
        "app/src/main/java/com/inshirah/app/core/designsystem/InshirahTheme.kt",
        "app/src/main/java/com/inshirah/app/features/home/HomeScreen.kt",
        "app/src/main/java/com/inshirah/app/features/adhkar/AdhkarScreen.kt",
        "app/src/main/java/com/inshirah/app/features/personal/PersonalScreen.kt",
        "app/src/main/java/com/inshirah/app/features/search/AssistantScreen.kt",
        "app/src/main/java/com/inshirah/app/data/preferences/Prefs.kt",
        "app/src/main/java/com/inshirah/app/domain/prayer/PrayerCalc.kt",
        "app/src/main/res/values/styles.xml",
        "app/src/test/java/com/inshirah/app/domain/prayer/PrayerCalcTest.kt",
        "app/src/test/java/com/inshirah/app/domain/search/SmartSearchTest.kt",
    ):
        require((ROOT / path).is_file(), f"Feature-first architecture file missing: {path}")

    for token in ("0xFF636363", "0xFF000000", "0xFFA576AD", "0xFFFF7BE1"):
        require(token in palette, f"Brand palette token missing: {token}")
    require("darkColorScheme" in theme and "BrandPalette.Gray" in theme and "BrandPalette.Black" in theme,
            "Material theme must use the approved gray/black brand base")
    require("0xFFE5E5E5" in palette, "Supporting text must maintain readable contrast on the gray canvas")
    manifest = read("app/src/main/AndroidManifest.xml")
    require('android:theme="@style/Theme.Inshirah"' in manifest, "Manifest must use the Inshirah system-bar theme")
    require("allowBackup=\"false\"" in manifest,
            "Sensitive personal data backup must remain disabled in v0.2.0")

    print("Inshirah project policy check passed: v0.4.0; minSdk 26; compileSdk 37.2; targetSdk 36; ARM32+ARM64; feature-first packages; 60/30/10 brand palette")
    return 0

if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except RuntimeError as exc:
        print(f"PROJECT POLICY CHECK FAILED: {exc}", file=sys.stderr)
        raise SystemExit(1)
