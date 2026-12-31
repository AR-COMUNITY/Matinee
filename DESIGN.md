# Design

Modern, quiet, premium. Video content supplies the color, the interface stays neutral. See `ui-reference/` for the approved screens.

## Color

| Token | Hex | Use |
|---|---|---|
| background | `#0A0A0A` | Every screen |
| surface | `#181818` | Inputs, secondary buttons, sheets |
| divider | `#262626` | Hairlines |
| textPrimary | `#F5F5F3` | Titles, body, primary button fill |
| textSecondary | `#A6A6A2` | Metadata, inactive tabs |
| accent | `#FF5B2E` | See below |
| onPrimary | `#0A0A0A` | Text and icons on the primary button |

Accent is allowed only on: playback progress, the active tab and nav item, the selected check mark, and the detected stream type label. Primary buttons stay off-white. Dark theme only, dynamic color off.

## Type

Archivo, bundled in the app. Screen title 30 bold, hero title 19 semibold, section title 18 semibold, row title 15 medium, metadata 13 regular, nav label 12. Use sp and tabular figures for time.

## Shape and spacing

- Screen side padding 20 dp
- Radius: thumbnails 8, inputs and buttons 12, circular play button
- Touch targets at least 48 dp
- Lists sit directly on the background, with no card containers

## Never

Gradients, glow, glass blur, purple or blue accents, colored card borders, emoji, shadows used as decoration.

## Icons

One outline set with a 2 dp stroke: Lucide, imported as vector drawables.

## Screens

**Video:** last played video is full-bleed at the top, with the title and actions over it and a thin progress line. Below: tabs Terbaru, Folder, Favorit, then rows with thumbnail, duration, name, folder, and size. Without history, the hero is absent and the title takes its place.

**Online:** URL field with the detected type, collapsible custom headers, Putar and Simpan, then saved links.

**Player:** landscape-first, controls over a flat dark scrim. Title, speed, PiP, and settings on top. Skip 10 seconds and play in the center. Seek bar, lock, and fit mode at the bottom. Brightness on the left, volume on the right.

**Pengaturan putar:** side panel in landscape so the video stays visible, bottom sheet in portrait. Tabs Kualitas, Audio, Subtitle.

Subtitles are white with a dark outline.

## Motion

Short and functional, about 150 to 250 ms. Controls fade, panels slide. Respect the system setting for removed animations.
