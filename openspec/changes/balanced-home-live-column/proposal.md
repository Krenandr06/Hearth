# Proposal

## Why

After trying the inputs column, the user wanted the home screen balanced and lighter. The background logo sat off-centre because the inputs column pushed the apps right. The inputs sat inside a whitish panel, too far from the screen edge. And the right side was empty, while live TV (antenna) deserves the same one-press access as HDMI.

## What Changes

- **Centred**: the apps are centred on the screen. When either side column is shown, both sides get the same padding. The background logo is centred on the screen too.
- **HDMI cards**: no panel around them. Each card is its own frosted "haze" card, resting angled in perspective toward the apps. The focused card swings flat, lifts a little and brightens (it never turns solid white). The column sits closer to the screen edge (20 dp).
- **Live TV column** on the right, mirroring the inputs (angled the other way):
  - **Live TV**: the antenna/cable tuner, opened in the TV's own TV app.
  - **Guide**: the TV's programme guide, when it has one.
  - **Up to 4 channels**: channels Hearth recently opened come first, then by number. Channels only appear if the TV lets Hearth read its channel list. Recents only cover channels opened from Hearth, because the system's watch history is private to system apps.
- Focus: Right from the end of any row enters the Live TV column, and Left returns to the same tile.
- Debug builds show a stand-in tuner, guide and channels on the emulator.

## Capabilities

### New Capabilities
- `live-column`: the right-hand Live TV column (tuner, guide, channels, Hearth-side recents) and opening items in the TV's own app.

### Modified Capabilities
- `input-rail`: labelled cards become angled haze cards with no panel, flat when focused, closer to the edge.
- `remote-input`: Right from the end of a row enters the Live TV column.
- `visual-design`: TV-safe layout allows the side columns inside the 5% margin, and the apps are centred.

## Impact

`SideColumn` (replaces `InputRail`), `live/` (`LiveSource`, `LiveRules`, debug `DevLive`), `FocusPolicy` (LIVE section), `MainActivity` (symmetric padding, second column), layouts and drawables. There is no new permission: channel reading uses the existing `READ_EPG_DATA`. On the TV, whether channels appear depends on the Live TV check, which still waits for the user's go-ahead.
