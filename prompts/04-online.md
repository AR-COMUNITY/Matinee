# Phase 04: Online

**Goal:** paste a link, play it, and save it for later.

## Tasks

1. Build the Online screen from the reference: URL field, detected type, custom headers, Putar, Simpan, saved links.
2. Validate input: trim spaces, accept only HTTP and HTTPS, and explain what is wrong in Indonesian.
3. Detect the type from the path, ignoring query parameters. If that is unclear, check the response content type with a short timeout. If still unknown, let the user choose HLS or MP4.
4. Offer paste from the clipboard through a button only. Never read the clipboard automatically.
5. Custom headers: Referer and User-Agent, plus optional extra name and value pairs. Apply them to every request of that item, including HLS playlists and segments, and never carry them over to another item.
6. Save links in Room: name, URL, type, headers, date added. Suggest a name from the file name or host.
7. Row menu: play, edit, copy link, delete with undo.
8. Accept shared text from other apps: take the first link and fill the field without playing it.
9. Exclude saved links and headers from cloud backup, since they can contain tokens.

## Acceptance

- Links with long query strings are detected correctly
- A stream that needs a Referer fails without it and plays with it
- Headers from one link are not sent for the next one
- Saved links survive an app restart
- Unit tests cover URL validation and type detection
