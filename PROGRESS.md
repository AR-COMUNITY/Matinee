# Progress

| Phase | Status | Date | Notes |
|---|---|---|---|
| 01 Foundation | done | 2026-12-31 | Tested on a phone by the user |
| 02 Core player | done | 2026-12-31 | Tested on a phone by the user. Unit tests play real MP4 and HLS files through the service with simulated codecs |
| 03 Local library | built, phone test pending | 2026-12-31 | Build, lint, and unit tests pass. Tests use a fake MediaStore |
| 04 Online | built, phone test pending | 2026-12-31 | Build, lint, and unit tests pass. Tests check headers against a real local HTTP server |
| 05 Full player | todo | | |
| 06 Release | todo | | |
| 07 Download | later | | |

## Decisions

- Kotlin stays on 2.4.21: Hilt 2.61 cannot read Kotlin 2.5 metadata. Lint reports the newer version, which is expected
- Compile SDK is 37.2 because the current Compose release needs 37.1 or later. Target SDK is 37
- AGP 9 compiles Kotlin itself, so there is no `kotlin-android` plugin. The root build file pins the Kotlin version
- Where the mockups and `DESIGN.md` differ (extra greys, 10 dp radius, hand-drawn icons), `DESIGN.md` wins
- `DESIGN.md` has no style for buttons and tabs, so 16 and 15 sp come from the mockups
- The bottom bar is custom: the Material one has a fixed height that cuts off large text, plus an indicator pill
- Text fields use the `TextFieldState` API, because the value-based one is deprecated
- Plain HTTP is allowed for the whole app, because people enter their own servers. Redirects between http and https are followed
- The player is its own activity, so orientation and hidden system bars stay out of the other screens, and back returns to the file manager after "open with"
- `PlaybackService` is not exported: only this app connects. System media controls still work through the platform session
- Leaving the player with back unloads the video. Going home or switching apps pauses it
- Playback resumes by itself when the phone gets its network back. If the phone is online and the server fails, the user retries
- Media3 logging is off in every build, because its messages can contain stream URLs
- The HTTP status is read from the error message: `MediaController` drops everything else. `PlaybackErrorTest` guards this on upgrades
- Custom headers live in the request metadata of one media item, and every item with headers gets its own data source. They go to playlists, segments, and keys, also after a redirect to another server
- Speed, PiP, settings, lock, brightness, and volume from the mockup are left out until Phase 05
- Robolectric was added for tests only, to check navigation without a device
- Coil was added for thumbnails and DataStore for the sort choice.
- Thumbnails come from the system, which also caches them on disk. Coil only keeps them in memory, so `coil-video` is not needed
- "Newest" means the date a video was added to the phone. The sort choice applies to the video list and to every folder. Folders are always ordered by name
- Search covers all videos and replaces the tabs while it is open
- The queue is the list as shown, and the next video starts by itself. It stays in memory, because a long list does not fit in an Intent
- Android 11 and above confirm a deletion with the system dialog. Below that the app asks first, and Android 10 adds its own dialog
- The Favorit tab and the hero from the mockup are left out until Phase 06
- Room is version 3 (`androidx.room3`), the current stable line. Its schemas are kept in `app/schemas` for later migrations
- The type comes from the path. When that is unclear the server is asked, but only after a tap on Putar or Simpan, never while typing. MP4 stands for every video that is a single file
- After a link was played, changing its host or path clears the headers in the form. Changing only the query keeps them, because that is usually a new token. Editing a saved link always keeps them
- Editing a saved link reuses the form at the top. The name is asked in a dialog when saving
- The list shows links without their query, because it can hold a token. Copied links are marked as sensitive
- The whole database is excluded from cloud backup. A direct transfer to a new phone still copies it
- The temporary link tester on Setelan is gone, the Online screen replaces it
- Font and icon licenses ship in `assets/licenses`

## Known issues

- Phase 03 still needs a check on a real phone: the permission dialogs, thumbnails, deletion, sharing, first load time, and scrolling with many videos
- Phase 04 still needs a check on a real phone: real streams with and without headers, sharing from other apps, pasting, the keyboard, and links after an app restart
- After the system closes the app, the player comes back to the same video but without the rest of its queue
- Debug APKs from a new cloud container have a new signing key, so the old debug app must be uninstalled first
