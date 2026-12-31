# Matinee

Android video player for local files and online streams (HLS and MP4).

- Package: `my.id.arifzyn.matinee`
- UI language: Indonesian, all copy in string resources
- Single user, no account, no backend, no analytics, no ads


## Stack

- Kotlin, Jetpack Compose, Material 3 as the base with a custom theme
- Media3: ExoPlayer, HLS, Session, UI Compose
- Hilt, Room, DataStore, Coroutines and Flow, Navigation Compose, Coil
- Gradle Kotlin DSL with a version catalog
- minSdk 26, target and compile SDK: latest stable

Media3 1.11.1 was listed on the official release page when this kit was written. Check the page before pinning, and keep every Media3 artifact on the same version. Never write library versions or Media3 APIs from memory: check the official docs or Context7 first.

## Architecture

- One app module, packages split by feature: `library`, `online`, `player`, `settings`, plus `core` for theme, database, and shared components
- In each feature: UI, ViewModel, and data. Add a domain layer only where logic is shared or non-trivial
- ViewModels expose one immutable UI state as a StateFlow. Composables stay stateless where possible
- One player instance for the whole app, owned by a MediaSessionService. UI connects through a MediaController and never creates its own player
- Room is the source of truth for history, favorites, and saved links. MediaStore is the source of truth for local files

## Rules

1. Work on one phase only. Do not start work from a later phase.
2. Before coding, read `DESIGN.md`, `PROGRESS.md`, and the phase file, then give a short plan.
3. Follow `DESIGN.md` exactly. Colors and text styles come from the theme, never hardcoded in screens.
4. Every screen handles loading, empty, error, and permission-denied states where they apply.
5. No placeholder buttons. If a control has no behavior yet, leave it out until its phase.
6. Keep files focused. Split a file when it holds more than one responsibility.
7. Never log full stream URLs or custom header values. They can contain tokens.
8. Stay with standard, unprotected streams. No DRM circumvention and no bundled content sources.
9. Do not add a library that the phase does not need. Explain any addition.
10. Run build, lint, and unit tests before reporting. Report failures honestly, and list what still needs testing on a real phone.
11. At the end, update `PROGRESS.md` and stop. Commit only when the user asks.
