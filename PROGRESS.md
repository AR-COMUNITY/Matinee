# Progress

| Phase | Status | Date | Notes |
|---|---|---|---|
| 01 Foundation | done | 2026-12-31 | Tested on a phone by the user |
| 02 Core player | done | 2026-12-31 | Tested on a phone by the user. Unit tests play real MP4 and HLS files through the service with simulated codecs |
| 03 Local library | done | 2026-12-31 | Tested on a phone by the user. Unit tests use a fake MediaStore |
| 04 Online | done | 2026-12-31 | Tested on a phone by the user. Unit tests check headers against a real local HTTP server |
| 05 Full player | done | 2026-12-31 | Tested on a phone by the user. Unit tests use a real multi-quality HLS stream and simulated codecs |
| 06 Release | built, phone test pending | 2026-12-31 | Build, lint, and unit tests pass, including the database update from version 0.5.0. The shrunk build has not run on a phone yet, and the user still has to create the release key |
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
- Robolectric was added for tests only, to check navigation without a device
- Coil was added for thumbnails and DataStore for the sort choice.
- Thumbnails come from the system, which also caches them on disk. Coil only keeps them in memory, so `coil-video` is not needed
- "Newest" means the date a video was added to the phone. The sort choice applies to the video list and to every folder. Folders are always ordered by name
- Search covers all videos and replaces the tabs while it is open
- The queue is the list as shown, and the next video starts by itself. It stays in memory, because a long list does not fit in an Intent
- Android 11 and above confirm a deletion with the system dialog. Below that the app asks first, and Android 10 adds its own dialog
- Room is version 3 (`androidx.room3`), the current stable line. Its schemas are kept in `app/schemas` for later migrations
- The type comes from the path. When that is unclear the server is asked, but only after a tap on Putar or Simpan, never while typing. MP4 stands for every video that is a single file
- After a link was played, changing its host or path clears the headers in the form. Changing only the query keeps them, because that is usually a new token. Editing a saved link always keeps them
- Editing a saved link reuses the form at the top. The name is asked in a dialog when saving
- The list shows links without their query, because it can hold a token. Copied links are marked as sensitive
- The whole database is excluded from cloud backup. A direct transfer to a new phone still copies it
- The temporary link tester on Setelan is gone, the Online screen replaces it
- `media3-ui` was added for one class, `SubtitleView`: the Compose module has nothing that draws subtitles
- Subtitle files from the phone are parsed with Media3 and drawn over the video by position. Adding them to the media item would reload the video. The content decides the format, because file managers rarely know subtitle types. Files that are not UTF-8 or UTF-16 are read as Windows-1252
- A subtitle next to the video is picked up by itself only on Android 9 and below. From Android 10 apps cannot see such files without full storage access
- Subtitles without a place of their own follow the position setting, also in VTT and ASS. Colors and fonts from the file are ignored, so text is always white with a dark outline
- Qualities with the same number of lines are one choice, and the player still switches between their bitrates. Only tracks the phone supports are listed
- Speed and track choices last for the video or queue that is open. Subtitle size and position count for every video
- Brightness belongs to the player window, so Android drops it when the player closes. Volume is the media volume of the phone
- Drags that start within 24 dp of a screen edge, or in the system gesture area when it is larger, are ignored. A full-width drag seeks two minutes, or the whole video when it is shorter
- Brightness, volume, skipping, seeking, and locking all have a control on screen, so TalkBack does not need gestures
- Automatic picture in picture is on by default. Closing the small window closes the video, also with background audio on
- The file picker pauses the video and does not open the small window
- Media3 writes some languages as macrolanguages, such as `ms-ind` for Indonesian. These are mapped back, otherwise Indonesian shows as Malay
- The history is its own package, because the player writes it, the library shows the hero, and Setelan opens the list
- The position is saved every five seconds of video, on pause, at the end, when another video starts, and when the player stops. Links are saved with their headers, in the same database that stays out of cloud backup
- A video counts as finished in its last 5 percent, but at least 5 seconds and at most 2 minutes before the end. Videos under a minute, live streams, and a first look of under 5 seconds start from the beginning
- The next video in the queue also continues from its own position. The notice with "Mulai dari awal" shows for six seconds
- The hero shows the latest unfinished video that still exists. Links always count as existing, because checking would send a request nobody asked for
- The hero scrolls away before the list, so small phones keep room for it. Links and low windows, such as landscape, get the hero without a picture
- The picture has a flat dark layer over it, so the title is readable on bright videos
- While the history is paused nothing is written, but older entries can still be continued
- Favorites and history keep the MediaStore ID. Favorites whose file is gone are hidden and not removed, because the video can come back with its memory card
- The database is version 2, with an automatic migration from version 1
- The release build uses the `optimization` block of AGP 9.3 and later, which shrinks code and resources. No own keep rules are needed: the libraries bring theirs
- Release signing reads `keystore.properties`, which is not in git. Without it the release APK is unsigned
- Previews live in the debug source set, so they are not part of the release
- Font and icon licenses ship in `assets/licenses`

## Known issues

- Phase 06 still needs a check on a real phone: the shrunk build with the acceptance lists of Phases 02 to 05, continuing after the app was closed, the hero, favorites, and history
- Startup and scrolling were not profiled, because there is no phone here. The libraries bring their own baseline profiles
- The first release with the user's own key cannot be installed over the test builds, which use a debug key. The test build has to be removed first, and its data with it
- A video opened from a file manager can only be continued from the history while Android still allows access to that file
- ASS and SSA are read with Media3's parser, which shows them as plain text. Lines keep a position from `\pos`, `\move` (its end point), and `\an`. Fonts, colors, karaoke, animation, drawings, and other effects are lost. Old SSA files (`[V4 Styles]`) are read without their styles
- Image subtitles inside a video, such as PGS from Blu-ray, keep their own size and place
- With background audio off, playback pauses when the app is left, but the play button in the notification still starts the sound, because that is an explicit choice
- The notification opens the app where it was. A video that came from a file manager may be in another task, so there it can open the library instead
- After the system closes the app, the player comes back to the same video but without the rest of its queue
- Debug APKs from a new cloud container have a new signing key, so the old debug app must be uninstalled first
