# Spec Delta

## MODIFIED Requirements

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
- **THEN** Hearth shows with the "Switch" entry or the previously focused tile focused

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
