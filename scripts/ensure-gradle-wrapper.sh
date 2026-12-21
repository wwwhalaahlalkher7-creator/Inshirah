#!/usr/bin/env bash
set -euo pipefail

GRADLE_VERSION="9.8.1"
GRADLE_DISTRIBUTION_SHA256="dce76f55f8e251a3a1f130eb120f30b3d271de2b76c9b0729d316b5a1b6dc01f"
WRAPPER_JAR_SHA256="3b8a25775a69158b5ad2b1d17a80a88dc7b40a352a73eb27d06c612a7ce68e98"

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
