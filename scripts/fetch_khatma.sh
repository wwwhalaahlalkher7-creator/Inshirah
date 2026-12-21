#!/usr/bin/env bash
# Builds khatma-alzain.zip (114 Opus files). Run once; finished downloads are kept in khatma-raw/.
set -euo pipefail
SRC="https://archive.org/download/Alzain-Mohammad-Ahmad"
export BITRATE="${BITRATE:-16k}"
mkdir -p khatma-raw khatma-opus

for n in $(seq -f '%03g' 1 114); do
  # A file with an .aria2 control file next to it is only partially downloaded.
  if [ ! -s "khatma-raw/$n.ogg" ] || [ -e "khatma-raw/$n.ogg.aria2" ]; then
    printf '%s/%s.ogg\n out=%s.ogg\n' "$SRC" "$n" "$n"
  fi
done > khatma-urls.txt

if [ -s khatma-urls.txt ]; then
  aria2c -i khatma-urls.txt -d khatma-raw -c -j 3 -x 4 -s 4 -k 1M \
    --lowest-speed-limit=10K --max-tries=10 --retry-wait=10 --connect-timeout=30 \
    --allow-overwrite=true --auto-file-renaming=false --summary-interval=60 --console-log-level=warn
fi

encode() {
  ffmpeg -nostdin -y -v error -i "$1" -vn -ac 1 -c:a libopus -b:a "$BITRATE" -application voip \
    "khatma-opus/$(basename "${1%.ogg}").opus"
}
export -f encode
printf '%s\n' khatma-raw/*.ogg | xargs -P "$(nproc)" -I{} bash -c 'encode {}'

count=$(find khatma-opus -name '*.opus' -size +1k | wc -l)
[ "$count" -eq 114 ] || { echo "Expected 114 surahs, got $count" >&2; exit 1; }
rm -f khatma-alzain.zip
(cd khatma-opus && zip -q -0 ../khatma-alzain.zip *.opus)
du -h khatma-alzain.zip
