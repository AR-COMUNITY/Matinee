# Phase 01: Foundation

**Goal:** a clean project that builds, with the final theme and navigation in place.

## Setup

- Confirm the JDK, Android SDK, and adb are available. If something is missing, tell the user what to install and stop.
- Create the Gradle project in the current folder. Do not overwrite the kit files.
- Initialize git with an Android ignore file. Keep signing files and local properties out of the repository.

## Tasks

1. Set up the version catalog with the stack from `CLAUDE.md`. Add a library only when this phase uses it.
2. Create the package structure and Hilt entry points.
3. Build the theme from `DESIGN.md`: color tokens, type scale with Archivo bundled, shapes. Disable dynamic color.
4. Support edge-to-edge with correct insets for the status bar, navigation bar, and display cutout.
5. Create the bottom navigation: Video, Online, Setelan. Preserve each tab's state when switching.
6. Build shared components: primary button, secondary button, text field, tab row, empty state, error state.
7. Setelan shows only the app version for now. Video and Online show their title and a proper empty state.
8. Add the app icon and a system splash screen: off-white play triangle on the background color.

## Acceptance

- Debug build installs and opens on a phone without a white flash
- All three tabs work, and back behaves normally
- Text stays readable at the largest system font size
- Build, lint, and unit tests pass
