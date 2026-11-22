# Spec Delta

## MODIFIED Requirements

### Requirement: TV-safe layout
All content SHALL stay inside a margin of at least 5 percent of the screen width and height, except the side columns (inputs and Live TV), which MAY sit closer to the edge (about 2 percent). The apps SHALL be centred on the screen: when either side column is shown, both sides SHALL get the same space. No side card SHALL overlap a tile. The clock and the settings icon SHALL share the top-right corner, the icon to the right of the clock.

#### Scenario: 1080p screen
- **WHEN** Hearth runs on a 1920×1080 screen
- **THEN** no tile, label, clock or icon is drawn within 96 px of the left or right edge or 54 px of the top or bottom edge, and side cards stay at least 40 px from the edge

#### Scenario: Collapsed rail beside tiles
- **WHEN** the inputs column is shown
- **THEN** no input card overlaps any tile, including a focused (lifted) tile in the first column

#### Scenario: Apps centred
- **WHEN** only the inputs column (or only the Live TV column) has cards
- **THEN** the apps' left and right margins are still equal
