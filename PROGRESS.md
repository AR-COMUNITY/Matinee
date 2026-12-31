# Progress

| Phase | Status | Date | Notes |
|---|---|---|---|
| 01 Foundation | built, phone test pending | 2026-12-31 | Build, lint, and unit tests pass. No phone or emulator was available |
| 02 Core player | todo | | |
| 03 Local library | todo | | |
| 04 Online | todo | | |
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
- Robolectric was added for tests only, to check navigation without a device
- Room, DataStore, Coil, and Media3 are not in the catalog yet. Add each in the phase that uses it
- Font and icon licenses ship in `assets/licenses`

## Known issues

- Phase 01 still needs a check on a real phone: cold start without a white flash, splash, icon, and insets with a notch and both navigation modes
