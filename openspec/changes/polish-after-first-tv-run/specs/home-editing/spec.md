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
