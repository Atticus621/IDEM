#!/usr/bin/env bash
# Build and publish an IDEM release to GitHub.
#
# Usage:
#   ./release.sh 0.2.0                 # tag v0.2.0, default notes
#   ./release.sh 0.2.0 notes.md        # tag v0.2.0, notes read from notes.md
#
# Before running, bump `versionName`/`versionCode` in app/build.gradle.kts and
# `AppInfo.VERSION` in data/model/AppInfo.kt to the same version.
set -euo pipefail

VERSION="${1:?usage: ./release.sh <version> [notes-file]}"
NOTES_FILE="${2:-}"

TAG="v${VERSION}"
APK="app/build/outputs/apk/debug/app-debug.apk"
ASSET="IDEM-${TAG}.apk"
REPO="Atticus621/IDEM"

if ! grep -q "versionName = \"${VERSION}\"" app/build.gradle.kts; then
  echo "warning: versionName in app/build.gradle.kts is not \"${VERSION}\"" >&2
fi

echo "==> Building debug APK…"
./gradlew assembleDebug

cp "$APK" "/tmp/${ASSET}"
echo "==> APK ready: /tmp/${ASSET}"

if [[ -n "$NOTES_FILE" ]]; then
  echo "==> Creating release ${TAG} (notes from ${NOTES_FILE})…"
  gh release create "$TAG" "/tmp/${ASSET}" --repo "$REPO" --title "IDEM ${TAG}" --notes-file "$NOTES_FILE"
else
  echo "==> Creating release ${TAG}…"
  gh release create "$TAG" "/tmp/${ASSET}" --repo "$REPO" --title "IDEM ${TAG}" --notes "IDEM ${TAG}"
fi

echo "==> Done: https://github.com/${REPO}/releases/tag/${TAG}"
