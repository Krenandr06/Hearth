# Spec Delta

## MODIFIED Requirements

### Requirement: TV-safe layout
All content SHALL stay inside a margin of at least 5 percent of the screen width and height. The collapsed inputs rail SHALL sit in the left margin and SHALL NOT overlap tiles. The clock and the settings icon SHALL share the top-right corner, the icon to the right of the clock.

#### Scenario: 1080p screen
- **WHEN** Hearth runs on a 1920×1080 screen
- **THEN** no tile, label, clock or icon is drawn within 96 px of the left or right edge or 54 px of the top or bottom edge, except the collapsed rail, which stays at least 32 px from the left edge

#### Scenario: Collapsed rail beside tiles
- **WHEN** the rail is collapsed
- **THEN** no rail icon overlaps any tile, including a focused (lifted) tile in the first column
