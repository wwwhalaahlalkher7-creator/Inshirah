#!/usr/bin/env python3
"""Validate Inshirah's v0.1.1 project policy before invoking Gradle."""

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

    require('namespace = "com.inshirah.app"' in app, "Android namespace changed unexpectedly")
    require('applicationId = "com.inshirah.app"' in app, "Application ID changed unexpectedly")
    require(re.search(r"\bminSdk\s*=\s*26\b", app) is not None, "minSdk must remain 26 (Android 8.0)")
    compile_sdk_37_0 = re.search(
        r"compileSdk\s*\{\s*version\s*=\s*release\(37\)\s*\{\s*minorApiLevel\s*=\s*0\s*\}\s*\}",
        app,
        re.DOTALL,
    )
    require(compile_sdk_37_0 is not None, "compileSdk must target Android 17 API 37.0")
    require(re.search(r"\btargetSdk\s*=\s*36\b", app) is not None, "targetSdk must remain 36")

    arm32 = '"armeabi-v7a"' in app
    arm64 = '"arm64-v8a"' in app
    require(arm32 and arm64, "Both ARM32 and ARM64 must remain enabled")
    require('"x86"' not in app and '"x86_64"' not in app, "Intel ABIs are not part of the target policy")

    version_name = re.search(r"^appVersionName=(.+)$", props, re.MULTILINE)
    version_code = re.search(r"^appVersionCode=(\d+)$", props, re.MULTILINE)
    require(version_name is not None and version_name.group(1).strip() == "0.1.1", "Expected appVersionName=0.1.1")
    require(version_code is not None and int(version_code.group(1)) == 2, "Expected appVersionCode=2")

    distribution = re.search(r"^distributionUrl=.*gradle-([0-9.]+)-bin\.zip$", wrapper, re.MULTILINE)
    checksum = re.search(r"^distributionSha256Sum=([0-9a-f]{64})$", wrapper, re.MULTILINE)
    require(distribution is not None and distribution.group(1) == "9.9.4", "Gradle Wrapper must use 9.9.4")
    require(checksum is not None, "Gradle distribution SHA-256 must be configured")
    require('agp = "9.6.0"' in catalog, "Expected Android Gradle Plugin 9.6.0")
    require('kotlin = "2.5.0"' in catalog, "Expected Kotlin 2.5.0")

    print("Inshirah project policy check passed: v0.1.1; minSdk 26; compileSdk 37.0; targetSdk 36; ARM32+ARM64; AGP 9.6.0; Gradle 9.9.4")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except RuntimeError as exc:
        print(f"PROJECT POLICY CHECK FAILED: {exc}", file=sys.stderr)
        raise SystemExit(1)
