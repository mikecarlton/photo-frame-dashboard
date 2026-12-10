# Adding videos to the frame's gallery

Run on the Mac, from the repo folder. Set `FRAME` to the frame's address (IP or DNS name).

```sh
cd ~/projects/photo-frame-dashboard
FRAME=<frame-ip-or-name>
export ANDROID_SERIAL=$FRAME:5555
adb connect $FRAME:5555
scripts/push-videos.sh ~/Movies/"Beach day.mov"
```

The script converts the video (H.264 MP4, at most 1280x720), makes a 192x192 thumbnail, copies
both to `/sdcard/Movies/gallery/` on the frame, and lists what is there. The video shows up the
next time someone opens the gallery from the menu icon.

## Variations

```sh
scripts/push-videos.sh ~/Movies/a.mov ~/Movies/b.mp4      # several at once
scripts/push-videos.sh --at 0:42 ~/Movies/"Beach day.mov" # choose the thumbnail frame
adb shell ls /sdcard/Movies/gallery                        # see what's on the frame
adb shell rm /sdcard/Movies/gallery/Beach_day.mp4 /sdcard/Movies/gallery/Beach_day.jpg   # remove one
```

`--at` applies to every video in that run, so push one video per run when each needs its own
time.

## How the thumbnail is picked

Without `--at`, the script skips the first 5 seconds of videos longer than 15 seconds (fade-ins,
black frames, title cards), then ffmpeg's `thumbnail` filter picks the most typical of the next
100 frames (about 3-4 seconds). The frame is scaled so its short side is 192 px and the centre is
cropped to 192x192, so the edges of wide videos are cut off.

## Tips

- **Order:** the gallery is sorted by file name, and spaces become `_`. Rename files first to
  control the order, e.g. `01 Beach day.mov`.
- **Speed:** copying over Wi-Fi runs at about 0.2 MB/s (roughly 80 minutes per hour of video).
  For a big batch, plug in USB and run `export ANDROID_SERIAL=` (empty) so the script uses the
  cable.
- **If adb says "offline":** run `adb disconnect`, then `adb connect $FRAME:5555` again.
- **iPhone videos:** export them from Photos first (File -> Export -> Export Unmodified
  Original). `.mov` and `.mp4` both work, as do older formats such as MPEG-1 `.mpg`, since the
  script converts everything.
