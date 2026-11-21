# remote-input Specification

## Purpose

Defines how the TV remote moves focus around the home screen and what Home and Back do there, so the launcher is predictable with only a D-pad.

## Requirements

### Requirement: Something is always focused
Whenever the home screen is visible, exactly one tile SHALL have focus. On first show it SHALL be the first top-row app, or the first grid tile if the top row is empty.

#### Scenario: Cold start focus
- **WHEN** Hearth opens for the first time with Netflix first in the top row
- **THEN** the Netflix tile is focused

#### Scenario: Returning from an app
- **WHEN** the viewer launches Spotify from the grid and later returns to Hearth with Back
- **THEN** the Spotify tile is focused again

### Requirement: D-pad moves between tiles
Left and Right SHALL move focus to the neighbouring tile and SHALL stop at the ends of a row without wrapping. Down from the top row SHALL move to the grid tile nearest below, Up from the first grid row SHALL move to the nearest top-row tile, and Up and Down inside the grid SHALL move one row.

#### Scenario: No wrap at row end
- **WHEN** the last tile of a grid row is focused and the viewer presses Right
- **THEN** focus stays on that tile

#### Scenario: Down from top row
- **WHEN** the third top-row tile is focused and the viewer presses Down
- **THEN** focus moves to the grid tile closest beneath it

#### Scenario: Left edge is reserved
- **WHEN** the leftmost tile of any row is focused and the viewer presses Left
- **THEN** focus stays on that tile (the left edge is kept for a future inputs rail)

### Requirement: Home and Back on the home screen
Pressing Home while Hearth is showing SHALL close any open menu or settings page, scroll to the top and focus the first top-row app. Back on the home screen with nothing open SHALL do nothing and SHALL NOT leave Hearth.

#### Scenario: Home while deep in the grid
- **WHEN** a tile in the fourth grid row is focused and the viewer presses Home
- **THEN** the screen scrolls to the top and the first top-row app is focused

#### Scenario: Back does not exit
- **WHEN** nothing is open on the home screen and the viewer presses Back
- **THEN** Hearth stays on screen with the same tile focused

### Requirement: Key repeat stays smooth
Holding a D-pad direction SHALL move focus repeatedly without queuing moves that finish after the key is released.

#### Scenario: Holding Down
- **WHEN** the viewer holds Down through a long grid and releases it
- **THEN** focus stops within one tile of where it was when the key was released
