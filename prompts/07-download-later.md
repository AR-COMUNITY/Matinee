# Phase 07: Download from URL

Run this only after the first release is stable.

**Goal:** save MP4 and HLS videos for offline playback inside the app.

## Tasks

1. Use the Media3 download service and its cache for both formats. Check the current docs first.
2. Before an HLS download, let the user choose the quality, audio, and subtitles. Show an estimated size when it can be calculated.
3. Show progress, pause, resume, cancel, and retry in the app and in a notification.
4. Offer a Wi-Fi only setting, on by default. Check free storage before starting.
5. Carry over the custom headers of each link, and explain clearly when a link expires mid-download.
6. Add a Download section with storage used and a delete option.
7. Play a finished download offline automatically when its link is opened.
8. Do not offer downloads for live or protected streams.
9. Explain in the interface that these downloads stay inside the app and do not appear in the gallery.

## Acceptance

- MP4 and HLS downloads play in airplane mode
- A download survives an app restart and a lost connection
- Deleting a download frees its storage
