# Phase 08: Back up and restore

Added after the kit, at the user's request.

**Goal:** keep saved links, history, and favorites when the app is removed or the phone changes.

## Tasks

1. Save links with their headers, the history with its positions, and favorites to a file the user places.
2. Offer a password that encrypts the file. Without one, warn that links and tokens can be read.
3. Before restoring, show what the file holds. Restoring adds to what is there and never deletes.
4. Find videos on the phone again by name and size, because their MediaStore IDs can change. Report the ones that are missing.
5. Explain that downloads are not part of the file.

## Acceptance

- A backup made before removing the app brings the data back after installing it again
- A wrong password, a damaged file, and a file that is no backup are explained and change nothing
- Restoring the same file twice adds nothing twice
