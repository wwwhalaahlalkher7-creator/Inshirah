#!/usr/bin/env bash
# Downloads Al-Zain's khatma and re-encodes it to Opus inside app assets.
set -euo pipefail
export SRC="https://archive.org/download/Alzain-Mohammad-Ahmad"
export OUT="app/src/main/assets/quran_audio/alzain"
export BITRATE="${BITRATE:-16k}"
mkdir -p "$OUT"

one() {
  set -euo pipefail
  [ -s "$OUT/$1.opus" ] && return 0
  local tmp; tmp=$(mktemp -d)
  curl -fsSL --retry 5 --retry-all-errors --connect-timeout 30 -o "$tmp/in.mp3" "$SRC/$1.mp3"
  ffmpeg -nostdin -v error -i "$tmp/in.mp3" -vn -ac 1 -c:a libopus -b:a "$BITRATE" -application voip "$tmp/out.opus"
  mv "$tmp/out.opus" "$OUT/$1.opus"
  rm -rf "$tmp"
}
export -f one

seq -f '%03g' 1 114 | xargs -P 4 -I{} bash -c 'one {}'
count=$(find "$OUT" -name '*.opus' -size +1k | wc -l)
[ "$count" -eq 114 ] || { echo "Expected 114 surahs, got $count" >&2; exit 1; }
du -sh "$OUT"
