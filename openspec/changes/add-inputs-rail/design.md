# Design

## Context

- Builds on `rewrite-simple-home` (synced to `openspec/specs/`). The home screen is one `RecyclerView` with a pure-Kotlin `FocusPolicy` deciding D-pad moves, and the left 5% was kept free.
- From the TV backup: HDMI comes from `com.sony.dtv.tvinput.external/.ExternalTvInputService`, the antenna tuner from `com.sony.dtv.tvinput.tuner/.AtscTunerInputService`, and `com.sony.dtv.tvx` handles `vnd.android.cursor.item/channel` (the passthrough/channel view intent). `READ_EPG_DATA` is `prot=normal` on this TV; `ACCESS_ALL_EPG_DATA` and `ACCESS_WATCHED_PROGRAMS` are `signature|privileged`.
- The emulator reports no TV inputs at all.

## Goals / Non-Goals

**Goals:** a rail that works the way the Input button does, with no extra memory cost when collapsed; a settings icon; a read-only answer to "can Hearth read the antenna channels on the BRAVIA?".

**Non-Goals:** playing video inside Hearth (`TvView`), channel rows, recents, Guide/channel keys. Those come in the live-TV change after the check has run on the TV.

## Decisions

1. **Input list from `TvInputManager`** (no permission): `tvInputList` filtered to `TYPE_HDMI`, parents only (`parentId == null`), skipping `isHidden(context)`. Name: `loadCustomLabel` → `loadLabel`. Sub-label: the label of a CEC child input (`parentId == this.id`). State: `getInputState` of the parent or any child (`CONNECTED` or `CONNECTED_STANDBY` = connected). Order: the number in the default label ("HDMI 2"), then id. Live updates via `TvInputCallback` while Hearth is started. Sorting and naming live in a pure `InputRules` object so they are unit-tested.
   *Alternative:* the old snapshot's `InputsRepository` (same API). Its logic is reused in a smaller form.
2. **Switching = hand-off**: `Intent(ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(id))`, which `tvx` handles. That's the same player as the Input button, so it costs Hearth no memory. On `ActivityNotFoundException` → toast. *Alternative:* `TvView` inside Hearth. The user declined it (memory, MediaTek video path risk).
3. **Inputs column** (changed at the user's request from an icon rail that expanded on focus): a 128 dp column at the 48 dp safe margin, with an "Inputs" heading and one card per input. A card is a rounded `surface_raised` rectangle holding the name (15 sp), the CEC device name (12 sp) and a status dot. When focused it turns white with dark text and scales 1.06. Its top aligns with the top row (`rail_top`), and it doesn't scroll. The list's start padding becomes 194 dp while there are inputs, so tiles shrink to about 123 dp (5 per row are kept, so the top row still fits 5). With no inputs the padding goes back to 48 dp. Banners are decoded for the wider layout so they stay sharp in both. There's no scrim and no expand/collapse: everything is legible at rest.
4. **Focus**: `FocusPolicy` gains `RAIL` and `GEAR` sections and accepts an empty grid. Left from column 0 → rail (last rail index); Right from rail → last content slot. Up from top row → gear; Down from gear → last top-row slot, or first content. Both stay pure and unit-tested. Rail entries and the gear are ordinary focusable views outside the `RecyclerView`. `MainActivity` keeps routing every D-pad key through the policy.
5. **Gear**: an `ImageView` in the top-right next to the `TextClock` (both inside one horizontal container, gear last), with the same white focus pill. It doesn't fade with scrolling, because it is only reachable from the top row (which scrolls the page to the top).
6. **Live TV check**: in `SettingsActivity`, run on a background thread. Tuner inputs = `TYPE_TUNER` (plus `TYPE_OTHER` from the Sony tuner package, logged). For each input, query `TvContract.buildChannelsUriForInput(id)` with projection `_id, display_number, display_name, browsable`. `SecurityException` → "access refused". The result is shown in a dialog and logged with tag `HearthLiveTv` for adb. No writes, no tuning.
7. **Debug stand-in inputs**: `src/debug/.../DevInputs.kt` returns three fake HDMI entries (one connected, CEC name "Nintendo Switch") when the real list is empty. `src/release/.../DevInputs.kt` returns an empty list. Selecting a fake input shows a toast.

## Risks / Trade-offs

- [Sony shows inputs as `TYPE_OTHER`, or as children differently than expected] → names and states are logged once at start (tag `HearthInputs`). A TV trial step checks them against the remote's Input list.
- [`tvx` doesn't accept the passthrough URI for an input] → toast, plus a trial-step check. The fallback (launching `tvx` and letting the Input button work) still exists.
- [The channel check shows 0 even though channels exist: an access filter, not an empty scan] → the dialog says "0 readable" and that this can mean "not allowed". The trial step compares it with Sony's channel list.
- [`READ_EPG_DATA` is protection level `dangerous` on newer Android] → on Android 9 it's install-time. On the emulator it may be ungranted, and then the check reports "access refused".

## Migration Plan

Emulator first. Then `docs/bravia-trial.md` step 3 gains rail checks, and a separate new step runs the Live TV check; both wait for a go-ahead. Rollback is unchanged (it's the same APK).
