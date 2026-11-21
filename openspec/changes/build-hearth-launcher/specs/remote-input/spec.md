# Spec Delta

## Purpose

Defines how the stock Google TV remote controls Hearth, so every screen is fully usable with the remote alone.

## ADDED Requirements

### Requirement: D-pad navigation
Every interactive element SHALL be reachable with the D-pad, and exactly one element SHALL have visible focus at all times on interactive screens.

#### Scenario: Move focus
- **WHEN** the viewer presses a D-pad direction
- **THEN** focus moves to the nearest element in that direction and shows a focus state within 100 ms

#### Scenario: Edge of a row
- **WHEN** the viewer presses a direction with no element beyond it
- **THEN** focus stays where it is

### Requirement: Select and long-press
Pressing Select SHALL activate the focused element. Holding Select SHALL trigger the element's secondary action where one exists.

#### Scenario: Activate
- **WHEN** the viewer presses Select on a focused tile
- **THEN** the tile's primary action runs

### Requirement: Back behavior
Back SHALL undo one level: close a message or edit mode first, then return from a full-screen view (HDMI or live TV) to home. On the home screen at its resting state, Back SHALL do nothing.

#### Scenario: Back on home
- **WHEN** the viewer presses Back on the home screen with no overlay open
- **THEN** the home screen stays and Hearth does not exit

### Requirement: Menu key
The Menu key SHALL enter edit mode for the focused tile when one is focused.

#### Scenario: Menu on a tile
- **WHEN** the viewer presses Menu while a tile is focused
- **THEN** edit mode begins for that tile

### Requirement: Input key
The Input key SHALL move focus to the HDMI rail when one is shown.

#### Scenario: Input key from home
- **WHEN** the viewer presses the Input key on the home screen
- **THEN** focus moves to the first HDMI rail entry

### Requirement: Guide key
The Guide key SHALL open the system live TV guide when live TV is available.

#### Scenario: Guide key
- **WHEN** the viewer presses Guide on a device with live TV
- **THEN** the live TV guide opens

### Requirement: Focus is restored
When the viewer returns to the home screen from an app, an input, or live TV, focus SHALL be on the tile or entry they left from.

#### Scenario: Return to the same tile
- **WHEN** the viewer launches an app from a tile and then returns Home
- **THEN** that tile has focus
