# Phase 03: Local Library

**Goal:** videos on the phone appear quickly, are easy to browse, and open in the player.

## Tasks

1. Request the right permission per Android version: legacy storage read on 12 and below, video media access on 13 and above, and partial access on 14 and above. Explain why before asking.
2. Handle every outcome: granted, partial with a way to choose more videos, denied, and permanently denied with a link to system settings.
3. Read videos from MediaStore: ID, name, folder, size, duration, resolution, date. Observe changes so new and deleted files update the list.
4. Terbaru tab: all videos, newest first. Folder tab: folders with video counts, opening to a folder screen. Leave out the Favorit tab until Phase 06.
5. Load thumbnails lazily with caching and stable placeholders. Scrolling must stay smooth with 1,000 videos.
6. Search by file name, with a short delay while typing.
7. Sort by date, name, size, and duration, in both directions. Remember the choice.
8. Row menu: play, share, details, delete. Use the system confirmation for deletion where the platform provides it, and handle older versions correctly.
9. Tapping a video opens the player, with the current list as its queue. Add previous and next to the player.

## Acceptance

- First list appears in about one second on a mid-range phone
- Partial access on Android 14 or above works and can be extended
- A file added or removed outside the app is reflected
- Files with a missing title or duration do not crash the list
- Unit tests cover sorting, search, and folder grouping
