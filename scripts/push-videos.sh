#!/usr/bin/env bash
# Converts videos for the frame's gallery and copies them over ADB.
#   scripts/push-videos.sh [--at SECONDS|MM:SS] video...
# Each video becomes <name>.mp4 (H.264 + AAC, at most 1280x720, hardware-decoded on RK3126)
# and <name>.jpg (192x192 thumbnail) in /sdcard/Movies/gallery/ on the frame. --at picks the
# thumbnail frame for every video given; otherwise ffmpeg picks a representative frame.
# Remove one: adb shell rm /sdcard/Movies/gallery/<name>.mp4 /sdcard/Movies/gallery/<name>.jpg
# Uses ANDROID_SERIAL if set (e.g. <frame-ip>:5555).
set -euo pipefail

AT=""
if [ "${1:-}" = "--at" ]; then AT="$2"; shift 2; fi
[ $# -gt 0 ] || { sed -n '2,8p' "$0"; exit 1; }

DEST=/sdcard/Movies/gallery
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

adb shell mkdir -p "$DEST"
adb shell pm grant com.wesbos.homehq android.permission.READ_EXTERNAL_STORAGE

for src in "$@"; do
  name=$(basename "${src%.*}" | tr -c 'A-Za-z0-9._\n-' '_')
  echo "== $src -> $name"
  ffmpeg -hide_banner -loglevel error -y -i "$src" \
    -vf "scale=1280:720:force_original_aspect_ratio=decrease,scale=trunc(iw/2)*2:trunc(ih/2)*2" \
    -c:v libx264 -profile:v high -level 4.0 -pix_fmt yuv420p -preset slow -crf 23 \
    -maxrate 3M -bufsize 6M -c:a aac -b:a 128k -ac 2 -movflags +faststart "$TMP/$name.mp4"

  crop="scale=192:192:force_original_aspect_ratio=increase,crop=192:192"
  if [ -n "$AT" ]; then
    ffmpeg -hide_banner -loglevel error -y -ss "$AT" -i "$TMP/$name.mp4" -frames:v 1 -vf "$crop" -q:v 3 "$TMP/$name.jpg"
  else
    # Skip a few seconds of fade-in on longer videos, then pick a typical frame from the next 100.
    dur=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$TMP/$name.mp4" | cut -d. -f1)
    ss=0; [ "${dur:-0}" -gt 15 ] && ss=5
    ffmpeg -hide_banner -loglevel error -y -ss "$ss" -i "$TMP/$name.mp4" -frames:v 1 \
      -vf "thumbnail=100,$crop" -q:v 3 "$TMP/$name.jpg"
  fi

  adb push "$TMP/$name.mp4" "$TMP/$name.jpg" "$DEST/"
done
adb shell ls -l "$DEST"
