# Phase 05: Full Player

**Goal:** complete the player with gestures, tracks, PiP, and background audio.

## Tasks

1. Gestures: vertical drag on the left for brightness and on the right for volume, horizontal drag to seek with a time preview, double tap on either side to skip 10 seconds. Leave the system gesture edges alone.
2. Brightness changes only the player window and resets on exit.
3. Lock mode: hides controls and ignores gestures, with one visible way to unlock.
4. Speed: 0.5x to 2x with pitch preserved.
5. Pengaturan putar panel. List only tracks that exist in the stream:
   - Kualitas: automatic plus available resolutions. Hide this tab for single-quality files
   - Audio: available languages and channel layout
   - Subtitle: off, embedded tracks, or a file from the phone
6. Load external SRT and VTT files. Check current Media3 support for ASS and SSA, and state its limits in `PROGRESS.md`. Pick up a subtitle automatically only when platform access rules allow it.
7. Subtitle settings: size and vertical position, saved for all videos.
8. PiP: enter from the button, and automatically when leaving during playback, controlled by a setting. Keep the correct aspect ratio, provide play and pause, and hide app controls.
9. Background audio as a setting, off by default. When on, playback continues with a media notification and lock screen controls. When off, playback pauses. PiP takes priority when both apply.
10. Ask for notification permission only when background audio is first enabled. Playback must still work if it is denied.
11. Expand Setelan with the options from this phase.

## Acceptance

- Gestures do not conflict with system back or the seek bar
- Changing quality, audio, or subtitle keeps the position
- PiP works from the button and from the home gesture, and returns to the same position
- Background audio respects the setting, calls, and headphone removal
- TalkBack can operate every control without gestures
