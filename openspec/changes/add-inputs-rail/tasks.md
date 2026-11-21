# Tasks

## 1. Focus model and input rules (pure Kotlin)

- [ ] 1.1 Extend `FocusPolicy` with `RAIL` and `GEAR` sections, rail count, an empty grid, Left→rail/Right→back, and Up→gear/Down→back; verify with `FocusPolicyTest` covering the remote-input delta scenarios
- [ ] 1.2 Add `InputRules` (HDMI ordering, name/CEC sub-label, connected state from parent+children) and verify with `InputRulesTest`

## 2. Inputs rail

- [ ] 2.1 `InputSource` over `TvInputManager` (live callback, hidden inputs skipped, logging) plus debug/release `DevInputs`; verify that the debug build on the emulator lists 3 stand-ins and the release build lists none
- [ ] 2.2 `InputRail` view (collapsed icons in the left margin, expanded with scrim and labels on focus, state dots) and the start padding change; verify with emulator screenshots collapsed and expanded, with no overlap of a lifted first-column tile
- [ ] 2.3 Select on an entry hands off with the passthrough intent, with a toast on failure; verify that the toast shows on the emulator (no handler) and that Home returns

## 3. Settings icon

- [ ] 3.1 Remove the Settings grid tile, add the gear next to the clock with a focus pill, and route Up/Down through the policy; verify on the emulator, including the "everything hidden" case

## 4. Live TV check and permission

- [ ] 4.1 Add `READ_EPG_DATA` to the manifest and the guard allow-list; verify that `./gradlew check` passes and still fails with `INTERNET`
- [ ] 4.2 Live TV check row and dialog in `SettingsActivity` (background query, refused/none/count/examples, `HearthLiveTv` log); verify the "no tuner" result on the emulator

## 5. Integration and docs

- [ ] 5.1 Run `./gradlew check` and a release build; re-run the earlier emulator scenarios (launch/back, Home, menu, move) with the rail and gear present
- [ ] 5.2 Update `README.md` and `docs/bravia-trial.md` (rail checks in step 3, a new go-ahead-gated Live TV check step, permission note); verify that every command matches what ran on the emulator

## Workflow follow-up

- Run the Live TV check on the BRAVIA only after the user's go-ahead, then propose the live-TV change (channels, recents) based on its result.
