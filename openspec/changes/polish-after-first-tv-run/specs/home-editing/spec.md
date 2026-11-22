# Spec Delta

## MODIFIED Requirements

### Requirement: Move a tile with the D-pad
Choosing Move SHALL put the tile in a moving state with a visible wiggle. Each D-pad press SHALL move it exactly one position within its section (top row or grid), even when the remote sends key repeats for a short press. Holding a direction SHALL keep moving it at a steady pace of about three steps per second. Select or Back SHALL finish the move. Moving SHALL NOT move a tile between sections or past the end of its section.

#### Scenario: Move right in the grid
- **WHEN** a grid tile is moving and the viewer presses Right then Select
- **THEN** the tile swaps places with its right-hand neighbour and the new order is kept

#### Scenario: Move stops at the Settings tile
- **WHEN** the last app in the grid is moving and the viewer presses Right
- **THEN** the tile stays where it is (the end of the grid; the Settings tile is now the gear icon)

#### Scenario: Short press with key repeats
- **WHEN** a tile is moving and the remote delivers one press as a key-down followed by repeats within 300 ms
- **THEN** the tile moves exactly one position

### Requirement: Settings page
The settings icon SHALL open a Hearth settings page over the home screen: the screen fades dark (it does not zoom) and a glass panel rises into place. The page SHALL offer a visible Back control, Hidden apps, Reset layout (with confirmation), Live TV check, Open TV settings (the system settings screen), and the Hearth version. The Back control, the remote's Back key and Home SHALL each return to the home screen, the reverse animation playing for Back.

#### Scenario: Reset layout
- **WHEN** the viewer chooses Reset layout and confirms
- **THEN** hidden apps are shown again, custom order is cleared, and the top row returns to the first-run default

#### Scenario: Open TV settings
- **WHEN** the viewer chooses Open TV settings
- **THEN** the TV's system Settings app opens

#### Scenario: Back control
- **WHEN** the settings page is open and the viewer moves Up to Back and presses Select
- **THEN** the panel and the dark fade away and focus returns to the settings icon

#### Scenario: Focus stays in the panel
- **WHEN** the settings page is open and the viewer presses any arrow
- **THEN** focus moves only between the page's own controls, never to tiles or inputs behind it
