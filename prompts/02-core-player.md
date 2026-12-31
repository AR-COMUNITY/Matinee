# Phase 02: Core Player

**Goal:** reliable playback of a local file, a direct MP4 URL, and an HLS stream.

## Tasks

1. Create the MediaSessionService that owns the single ExoPlayer instance, with audio focus and pause on headphone disconnect. Declare the media playback foreground service type and its permissions.
2. Create a playback connection in `core` that wraps the MediaController and exposes playback state as a Flow: loading, ready, playing, ended, error, position, duration, buffered position.
3. Define one playable item model: ID, title, URI, source type, optional headers, optional start position. Library and Online will both use it.
4. Build the player screen with the Media3 Compose surface and the approved layout: back, title, play and pause, skip 10 seconds each way, seek bar with times, fit mode (fit, crop, stretch).
5. Controls hide after about 3 seconds while playing and toggle on tap. They stay visible while paused or seeking.
6. Use landscape and immersive mode for landscape videos. Portrait videos stay portrait. Restore the system bars on exit.
7. Keep the screen on only while playing.
8. Playback survives rotation without restarting.
9. Map errors to clear Indonesian messages: no connection, link not found or expired, access refused, unsupported format, file missing. Offer retry where it can help.
10. Accept the system "open with" action for video files, so the player can be tested before the library exists.
11. Live HLS streams have no fixed duration: show a live label in place of the total time.
12. In debug builds only, add an entry on Setelan with the user's own test URLs. It must not exist in release.

## Notes

- Load HLS through the Media3 HLS module and let it choose quality automatically.
- Plain HTTP links must work because users enter their own servers. Allow cleartext deliberately and record the decision in `PROGRESS.md`.

## Acceptance

- A local video opened from the file manager plays
- An MP4 URL and an HLS URL play, seek, and recover after the connection drops
- Rotation does not restart playback
- A broken link shows a readable error, not a crash
- Leaving the player stops playback for now
