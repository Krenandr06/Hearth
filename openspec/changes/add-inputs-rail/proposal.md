# Proposal

## Why

Dad switches the BRAVIA to HDMI (the Switch) all the time, and with the stock launcher gone the only way there is Sony's Input button. Hearth left the left edge free for this. Settings also take up a grid tile; a small icon next to the clock is tidier. Live TV channels with "recents" were also requested, but whether an ordinary app can read the antenna channels on this TV is unknown. So this change adds a read-only check now, and live TV gets its own change once the check has run on the TV.

## What Changes

- **Inputs column** on the left: one labelled card per visible HDMI input, with the TV's own name for it (e.g. "Switch") and a CEC device name under it when known. A filled dot means something is connected; a hollow ring means nothing is. The cards sit under an "Inputs" heading, beside the top row. The apps move right to make room (tiles about 15% smaller, still 5 per row), and use the full width when there are no inputs. Selecting an input asks Sony's TV app to show it (the same path as the remote's Input button). Home brings you back. (Changed during implementation at the user's request: originally icons that expanded on focus.)
- **Settings icon** (gear) in the top-right corner, right of the clock, reached with Up from the top row. **BREAKING** (UI): the "Hearth settings" tile at the end of the grid is removed.
- **Live TV check** on the settings page: lists the TV's tuner inputs and how many channels Hearth can read, with a few examples. Read-only; nothing is played or saved.
- **New permission** `com.android.providers.tv.permission.READ_EPG_DATA` (install-time on this TV, no prompt, local only) for that check. The `./gradlew check` guard allows exactly this one.
- Debug builds only: stand-in HDMI inputs when the device has none (the emulator), so the rail can be tested. Release builds never show fake inputs.

## Capabilities

### New Capabilities
- `input-rail`: listing HDMI inputs, their connected state, the collapsed/expanded rail, and switching to an input.
- `live-tv-probe`: the read-only settings-page check of tuner inputs and readable channels.

### Modified Capabilities
- `launcher-home`: the Settings tile requirement is replaced by a settings icon.
- `remote-input`: focus can land on the rail and the settings icon; Left from the first column enters the rail.
- `home-editing`: the settings page opens from the icon and gains the Live TV check; no tile menu on the settings icon.
- `visual-design`: the left margin holds the rail; the top-right holds the clock and the gear.
- `runtime-constraints`: one allowed permission, `READ_EPG_DATA`.

## Impact

- **Code**: new `inputs/` package (input source, rail view), `MainActivity` focus handling and layout, `FocusPolicy` (rail and gear slots, empty grid allowed), `HomeAdapter` (Settings item removed), `SettingsActivity` (Live TV check), manifest (permission), `app/build.gradle.kts` (allow-list), `src/debug` stand-in inputs.
- **TV**: the check is only meaningful on the BRAVIA. Running it is a new step in `docs/bravia-trial.md` that waits for a go-ahead. Live TV channels and recents are **not** built here; a follow-up change decides how, based on the check's result.
