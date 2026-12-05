# remote-input Specification

## Purpose

Defines how the TV remote moves focus around the home screen and what Home and Back do there, so the launcher is predictable with only a D-pad.

## Requirements

### Requirement: Something is always focused
Whenever the home screen is visible, exactly one element SHALL have focus: a tile, a rail entry, or the settings icon. On first show it SHALL be the first top-row app, or the first grid tile if the top row is empty, or the settings icon if there are no apps.

#### Scenario: Cold start focus
- **WHEN** Hearth opens for the first time with Netflix first in the top row
- **THEN** the Netflix tile is focused

#### Scenario: Returning from an app
- **WHEN** the viewer launches Spotify from the grid and later returns to Hearth with Back
- **THEN** the Spotify tile is focused again

#### Scenario: Returning from an input
- **WHEN** the viewer switches to "Switch" from the rail and later presses Home
- **THEN** Hearth shows with the "Switch" card or the previously focused tile focused

### Requirement: D-pad moves between tiles
Left and Right SHALL move focus to the neighbouring tile and SHALL stop at the ends of a row without wrapping. Down from the top row SHALL move to the grid tile nearest below, Up from the first grid row SHALL move to the nearest top-row tile, and Up and Down inside the grid SHALL move one row. Left from the first column SHALL enter the inputs rail when it is shown, and Up from the top row SHALL move to the settings icon.

#### Scenario: No wrap at row end
- **WHEN** the last tile of a grid row is focused and the viewer presses Right
- **THEN** focus stays on that tile

#### Scenario: Down from top row
- **WHEN** the third top-row tile is focused and the viewer presses Down
- **THEN** focus moves to the grid tile closest beneath it

#### Scenario: Left edge is reserved
- **WHEN** the TV reports no HDMI inputs, the leftmost tile of any row is focused, and the viewer presses Left
- **THEN** focus stays on that tile

#### Scenario: Into the rail and back
- **WHEN** the first tile of a row is focused, the viewer presses Left, then Right
- **THEN** focus moves to the rail, then returns to the same tile

#### Scenario: Up to settings
- **WHEN** any top-row tile is focused and the viewer presses Up, then Down
- **THEN** focus moves to the gear icon, then back to that top-row tile

#### Scenario: Inside the rail
- **WHEN** a rail entry is focused and the viewer presses Up or Down
- **THEN** focus moves to the neighbouring entry and stops at the first and last without wrapping

### Requirement: Home and Back on the home screen
Pressing Home while Hearth is showing SHALL close any open menu or settings page, scroll to the top and focus the first top-row app. Back on the home screen with nothing open SHALL do nothing and SHALL NOT leave Hearth.

#### Scenario: Home while deep in the grid
- **WHEN** a tile in the fourth grid row is focused and the viewer presses Home
- **THEN** the screen scrolls to the top and the first top-row app is focused

#### Scenario: Back does not exit
- **WHEN** nothing is open on the home screen and the viewer presses Back
- **THEN** Hearth stays on screen with the same tile focused

### Requirement: Apps button opens Hearth (optional)
When the viewer has turned on "Enable Apps Button" (shown as Active) in Hearth's settings and enabled Hearth's accessibility service, pressing the remote's Apps button (KEYCODE_ALL_APPS) SHALL open Hearth as Home does. Hearth SHALL act on no other key, SHALL request key events only while the setting is on, and the setting SHALL be off by default.

#### Scenario: Apps from inside an app
- **WHEN** the setting is on, Netflix is playing and the viewer presses Apps
- **THEN** Hearth opens

#### Scenario: Setting off
- **WHEN** the setting is off and the viewer presses Apps
- **THEN** Hearth does nothing and the TV handles the key as before

### Requirement: Key repeat stays smooth
Holding a D-pad direction SHALL move focus repeatedly without queuing moves that finish after the key is released.

#### Scenario: Holding Down
- **WHEN** the viewer holds Down through a long grid and releases it
- **THEN** focus stops within one tile of where it was when the key was released
