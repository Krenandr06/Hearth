# visual-design Specification

## Purpose

Defines Hearth's single, Apple TV-like look on a 1080p TV: tiles, focus feedback, backdrop, clock and motion. It is calm, legible from the sofa, and does nothing unprompted.

## Requirements

### Requirement: Banner tiles
Each app SHALL be shown as a 16:9 tile with rounded corners, using the app's TV banner. An app without a banner SHALL get a tile with its icon centred on a solid colour taken from the icon, and its name below the icon.

#### Scenario: App with a TV banner
- **WHEN** Netflix provides a TV banner
- **THEN** its tile shows that banner filling the rounded 16:9 tile

#### Scenario: App without a banner
- **WHEN** an app only provides a launcher icon
- **THEN** its tile shows the icon centred on a solid colour with the app name

### Requirement: Focus lift
The focused tile SHALL scale up by about 10 percent with a soft shadow, and the app's name SHALL appear beneath it. The change SHALL animate in under 200 ms and SHALL reverse when focus leaves. Unfocused tiles SHALL show no name and no motion.

#### Scenario: Focus moves
- **WHEN** focus moves from YouTube to Netflix
- **THEN** YouTube settles back to normal size and loses its label while Netflix lifts and shows "Netflix"

### Requirement: Top shelf backdrop
The upper part of the screen SHALL show a large, softly blurred, dimmed version of the focused app's banner behind the top row, cross-fading when focus changes, so the top row reads clearly against it.

#### Scenario: Backdrop follows focus
- **WHEN** focus moves from Netflix to Spotify
- **THEN** the backdrop cross-fades from Netflix's artwork to Spotify's

### Requirement: Clock
The top-right corner SHALL show the current time in the device's 12- or 24-hour setting, updated every minute.

#### Scenario: Minute changes
- **WHEN** the device clock passes from 9:59 to 10:00
- **THEN** the clock shows 10:00 within a few seconds

### Requirement: One dark theme
Hearth SHALL use a single dark theme with high-contrast white text and no user-selectable looks, wallpapers, seasonal decorations or ambient animation.

#### Scenario: Idle home screen
- **WHEN** the home screen is left untouched
- **THEN** nothing on it moves except the clock changing each minute

### Requirement: TV-safe layout
All content SHALL stay inside a margin of at least 5 percent of the screen width and height. The inputs cards SHALL sit in their own column left of the apps and SHALL NOT overlap tiles. The clock and the settings icon SHALL share the top-right corner, the icon to the right of the clock.

#### Scenario: 1080p screen
- **WHEN** Hearth runs on a 1920×1080 screen
- **THEN** no tile, label, card, clock or icon is drawn within 96 px of the left or right edge or 54 px of the top or bottom edge

#### Scenario: Collapsed rail beside tiles
- **WHEN** the inputs column is shown
- **THEN** no input card overlaps any tile, including a focused (lifted) tile in the first column
