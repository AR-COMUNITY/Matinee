# Phase 06: History, Favorites, and Release

**Goal:** finish the daily-use features and produce a signed release build.

## Tasks

1. Save playback position regularly and on pause, exit, and process stop. Resume automatically, with an option to start over.
2. Treat a video as finished near the end, and do not resume it. Skip resume for very short videos and live streams.
3. Show the latest unfinished video in the hero on the Video screen, local or online. Tapping it resumes. Hide it when the source no longer exists.
4. Add a history screen, opened from Setelan, with delete one, clear all, and a switch to pause history.
5. Add favorites for local videos, and the Favorit tab. Handle files that were deleted later.
6. Review every screen against `ui-reference/` and `DESIGN.md`, and fix the differences.
7. Check small phones, large fonts, landscape, tablets, and process death.
8. Profile startup and list scrolling on a release build. Fix real problems only.
9. Enable code shrinking and test playback again, because shrinking can break reflection.
10. Set up release signing from local, untracked configuration. The user creates the keystore and enters its passwords personally. Remind them to back it up.
11. Write a short README with features, requirements, and build steps, plus a privacy note stating what stays on the device.

## Acceptance

- Closing the app mid-video and reopening resumes within a few seconds of the last position
- Release APK installs and passes the acceptance lists of Phases 02 to 05
- Release build contains no debug screens, test URLs, or sensitive logs
- Upgrading from the previous version keeps all data
