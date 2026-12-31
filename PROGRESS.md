# Progress

| Phase | Status | Date | Notes |
|---|---|---|---|
| 01 Foundation | done | 2026-12-31 | Tested on a phone by the user |
| 02 Core player | done | 2026-12-31 | Tested on a phone by the user. Unit tests play real MP4 and HLS files through the service with simulated codecs |
| 03 Local library | done | 2026-12-31 | Tested on a phone by the user. Unit tests use a fake MediaStore |
| 04 Online | done | 2026-12-31 | Tested on a phone by the user. Unit tests check headers against a real local HTTP server |
| 05 Full player | done | 2026-12-31 | Tested on a phone by the user. Unit tests use a real multi-quality HLS stream and simulated codecs |
| 06 Release | done | 2026-12-31 | Tested on a phone by the user. The user still has to create the release key |
| 07 Download | done | 2026-12-31 | Tested on a phone by the user. Unit tests download real MP4 and HLS files from a local server and play them with the server off |
| 08 Backup | done | 2026-12-31 | Added after the kit, at the user's request. Tested on a phone by the user |
| 09 Player comfort | done | 2026-12-31 | Added after the kit, at the user's request. Build, lint, and unit tests pass. Tested on a phone by the user |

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
- Downloads use the Media3 download service. The list, the files, and their links and headers live in Media3's own database and a private folder. Neither goes to a backup or to a new phone, because the list without the files would be wrong
- Every download has its own cache keys, so two links to the same video never share files, and deleting one always frees all of its storage
- The ID of a download is a hash of its link, because it appears in settings and notifications
- The player looks for a finished download before it plays a link. So the form, a saved link, the history, and the hero all play offline, also without the headers. A download that is not finished is ignored
- Media3 does not keep the processor awake for downloads, so the service holds a wake lock while one is running
- Downloads run one at a time. An HLS video loads three parts at once
- "Hanya Wi-Fi" means a connection without a data limit. A hotspot that Android counts as metered also waits
- HLS starts with the best quality up to 1080 lines, and with Indonesian subtitles when there are any. The estimate is the bitrate from the playlist times the duration
- A download only starts when 200 MB stay free after it
- Codes 401, 403, 404, and 410 count as an expired link, and so does a web page in place of a file. A retry then loads the playlists again, because they can hold new links to the parts. Parts that were saved are kept
- Plain AES-128 HLS can be downloaded, because the player opens it without a license. SAMPLE-AES and every DRM key format are refused
- Pausing, failing, and finishing each leave their own notification, because the running one disappears with the service
- `DESIGN.md` does not mention Unduh. It is a secondary button under Putar and Simpan, and the list opens from the Online screen. Its progress line is off-white, because the accent is kept for playback
- A backup is one JSON file. With a password its content is encrypted with AES-256-GCM, and the key comes from PBKDF2 with SHA-256 and 600,000 rounds. These are part of Android, so no library was added
- The password is optional, because losing it loses the backup. Without one the dialog warns first
- If Android closes the app while the file picker is open, nothing is written, because the password is gone and the file would be readable
- Restoring only adds. Links count as the same when the URL and the headers match. Of two history entries the later one stays. Everything is written in one transaction
- Videos on the phone are found again by name and size. Their MediaStore IDs alone could point to another video on another phone
- Entries in a backup pass the same link and header checks as typed ones, so an edited file cannot make the app open its own files
- Settings are not part of a backup. Android keeps those in its own backup
- Media3 cannot move subtitles. For earlier lines the text renderer is told a later position. For later lines the screen holds them back, because a renderer that lags behind would keep the video from ending
- The wrapped text renderer no longer hears from ExoPlayer where the video ends, so it counts as ended once everything was read. Check this again when Media3 is updated
- Moved subtitles belong to one video and are not stored
- The sleep timer belongs to the app, not to a video. It pauses once and never interrupts a video that is started afterwards
- Holding a finger on the picture gives 2x, but not while paused and not on live streams. A drag during the hold does nothing
- `DESIGN.md` lists three tabs in the playback panel. Timer is a fourth one, because the panel already holds what is changed during playback
- Controls keep the same distance from both sides when the camera cutout is on one of them, so they stay centered. The panel only makes room for a cutout on an edge that it touches (1.3.1)
- A tap on the picture acts at once and does not wait for a second one. A second tap close to the first within 300 ms counts as a double tap before any button sees it, because the first one can bring up a button under the finger. The middle fifth of the screen has no double tap, because it belongs to the play button (1.3.2)
- The controls stay composed while hidden, so they appear without a hitch. They are not placed then, so they get no touches and TalkBack does not find them
- The loading circle waits 300 ms, so short jumps do not flash. Brightness changes in steps of one percent, because each change lays the window out again

## Known issues

- How smooth 1.3.2 feels can only be judged on a real phone, above all the picture that now slides aside for the settings panel
- The even controls and the panel of 1.3.1 still need a check on the user's phone, in both landscape directions
- When subtitles from the video come later, the lines right after a jump are missing for as long as they were moved. Subtitles from a file do not have this
- When subtitles from a stream come earlier, lines that are not loaded yet appear once they are
- Videos that were opened from another app, and videos that were renamed or changed since the backup, are not found again
- After the phone restarts, or after Android stops the service, downloads continue when Matinee is opened. Android 15 and above allow about six hours per day in the background
- A link that expired cannot be replaced inside a download. A new link starts a new download
- An MP4 with DRM is only recognized when the protection is described in its first 64 KB. Otherwise it downloads and then does not play
- The size of an HLS video is unknown when its playlist has no bitrate

- Startup and scrolling were not profiled, because there is no phone here. The libraries bring their own baseline profiles
- The first release with the user's own key cannot be installed over the test builds, which use a debug key. The test build has to be removed first, and its data with it
- A video opened from a file manager can only be continued from the history while Android still allows access to that file
- ASS and SSA are read with Media3's parser, which shows them as plain text. Lines keep a position from `\pos`, `\move` (its end point), and `\an`. Fonts, colors, karaoke, animation, drawings, and other effects are lost. Old SSA files (`[V4 Styles]`) are read without their styles
- Image subtitles inside a video, such as PGS from Blu-ray, keep their own size and place
- With background audio off, playback pauses when the app is left, but the play button in the notification still starts the sound, because that is an explicit choice
- The notification opens the app where it was. A video that came from a file manager may be in another task, so there it can open the library instead
- After the system closes the app, the player comes back to the same video but without the rest of its queue
- Debug APKs from a new cloud container have a new signing key, so the old debug app must be uninstalled first
