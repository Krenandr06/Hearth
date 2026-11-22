# home-editing Specification

## Purpose

Lets the viewer arrange the home screen with the remote alone (move, favourite, hide, restore, reset) and keeps that arrangement across restarts, stored only on the TV.

## Requirements

### Requirement: Hold Select opens the tile menu
Holding Select (or pressing Menu) on an app tile SHALL open a small menu for that app with Move, Add to top row or Remove from top row, and Hide. Back SHALL close the menu without changes. Rail entries and the settings icon SHALL NOT open a menu.

#### Scenario: Open and dismiss the menu
- **WHEN** the viewer holds Select on the YouTube tile and then presses Back
- **THEN** the menu appears for YouTube and then closes, and the layout is unchanged

#### Scenario: No menu on the Settings tile
- **WHEN** the viewer holds Select on the settings (gear) icon, which replaces the Settings tile
- **THEN** no tile menu opens

### Requirement: Move a tile with the D-pad
Choosing Move SHALL put the tile in a moving state with a visible wiggle. Each D-pad press SHALL move it one position within its section (top row or grid), and Select or Back SHALL finish the move. Moving SHALL NOT move a tile between sections or past the Settings tile.

#### Scenario: Move right in the grid
- **WHEN** a grid tile is moving and the viewer presses Right then Select
- **THEN** the tile swaps places with its right-hand neighbour and the new order is kept

#### Scenario: Move stops at the Settings tile
- **WHEN** the last app in the grid is moving and the viewer presses Right
- **THEN** the tile stays where it is

### Requirement: Top row membership
Add to top row SHALL move the app to the end of the top row when it has fewer than 5 apps, otherwise the option SHALL be unavailable. Remove from top row SHALL move the app to the start of the grid.

#### Scenario: Add to a full top row
- **WHEN** the top row holds 5 apps and the viewer opens the menu on a grid app
- **THEN** Add to top row is not offered

### Requirement: Hide and restore apps
Hide SHALL remove the app from the home screen. The Settings page SHALL list hidden apps and let the viewer show each one again, after which it returns at the end of the grid.

#### Scenario: Hide then restore
- **WHEN** the viewer hides Tubi, then opens Settings → Hidden apps and selects Tubi
- **THEN** Tubi is gone from the home screen after hiding and is back at the end of the grid after restoring

### Requirement: Settings page
The settings icon SHALL open a Hearth settings page offering Hidden apps, Reset layout (with confirmation), Live TV check, Open TV settings (the system settings screen), and the Hearth version. Back SHALL return to the home screen.

#### Scenario: Reset layout
- **WHEN** the viewer chooses Reset layout and confirms
- **THEN** hidden apps are shown again, custom order is cleared, and the top row returns to the first-run default

#### Scenario: Open TV settings
- **WHEN** the viewer chooses Open TV settings
- **THEN** the TV's system Settings app opens

### Requirement: Layout persists locally
Order, top-row membership and hidden apps SHALL be stored on the device only and SHALL survive Hearth restarts and TV reboots. Entries for apps that are not installed SHALL be ignored without disturbing the others, and SHALL be pruned the next time the viewer edits the layout.

#### Scenario: Survives restart
- **WHEN** the viewer reorders the top row and Hearth's process is killed and restarted
- **THEN** the top row keeps the new order

#### Scenario: Uninstalled app in saved layout
- **WHEN** the saved order references an app that has been uninstalled
- **THEN** the remaining apps keep their relative order and the missing app is ignored
