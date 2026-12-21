#!/usr/bin/env bash
set -euo pipefail

GRADLE_VERSION="9.9.4"
GRADLE_DISTRIBUTION_SHA256="b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b"
WRAPPER_JAR_SHA256="621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8"

if [[ ! -f "gradle/wrapper/gradle-wrapper.jar" || ! -f "gradlew" || ! -f "gradlew.bat" ]]; then
  if ! command -v gradle >/dev/null 2>&1; then
    echo "Gradle is required to bootstrap the missing Wrapper files." >&2
    exit 1
  fi

  gradle --no-daemon :wrapper \
    --gradle-version "${GRADLE_VERSION}" \
    --distribution-type bin \
    --gradle-distribution-sha256-sum "${GRADLE_DISTRIBUTION_SHA256}"
fi

chmod +x gradlew
ACTUAL_WRAPPER_SHA256="$(sha256sum gradle/wrapper/gradle-wrapper.jar | awk '{print $1}')"
if [[ "${ACTUAL_WRAPPER_SHA256}" != "${WRAPPER_JAR_SHA256}" ]]; then
  echo "Gradle Wrapper JAR checksum mismatch." >&2
  echo "Expected: ${WRAPPER_JAR_SHA256}" >&2
  echo "Actual:   ${ACTUAL_WRAPPER_SHA256}" >&2
  exit 1
fi
./gradlew --no-daemon --version
