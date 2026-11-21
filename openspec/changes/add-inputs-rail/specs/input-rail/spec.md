# Spec Delta

## Purpose

Lets the viewer see the TV's HDMI inputs, whether a device is connected to each, and switch to one from the home screen with the remote.

## ADDED Requirements

### Requirement: Rail lists HDMI inputs
The home screen SHALL show a rail on the left edge with one entry per HDMI input the TV reports, excluding inputs the viewer has hidden in the TV's settings, in HDMI number order. With no HDMI inputs the rail SHALL NOT be shown.

#### Scenario: Three inputs
- **WHEN** the TV reports HDMI 1, HDMI 2 and HDMI 3
- **THEN** the rail shows three entries in that order

#### Scenario: No inputs
- **WHEN** the TV reports no HDMI inputs
- **THEN** no rail is drawn and Left from the first column does nothing

### Requirement: Input names
Each entry SHALL use the name the viewer gave the input in the TV's settings, falling back to the TV's default name. When a connected device announces its own name (HDMI-CEC), that name SHALL be shown under it.

#### Scenario: Renamed input
- **WHEN** HDMI 2 was renamed "Switch" in the TV's settings
- **THEN** the rail shows "Switch" for it

### Requirement: Connected state
Each entry SHALL show whether a device is connected (a filled dot) or not (a hollow ring, dimmed), so the states differ by shape as well as colour. The state SHALL update while the home screen is open.

#### Scenario: Device plugged in
- **WHEN** a device is connected to HDMI 3 while Hearth is showing
- **THEN** the HDMI 3 entry changes to connected within 2 seconds

### Requirement: Collapsed and expanded rail
While focus is elsewhere the rail SHALL show only small icons with their state, inside the left margin. When an entry has focus the rail SHALL expand over the grid with a dark backdrop and show the names, and collapse again when focus leaves.

#### Scenario: Entering the rail
- **WHEN** the viewer presses Left from the first column
- **THEN** the rail expands, showing the input names, with one entry focused

### Requirement: Switching to an input
Selecting an entry SHALL ask the TV's own TV app to show that input full screen, whether or not a device is connected. If no app can show it, Hearth SHALL stay on screen and show a short message.

#### Scenario: Watch the Switch
- **WHEN** the viewer selects "Switch"
- **THEN** the TV shows HDMI 2 full screen, and pressing Home returns to Hearth

#### Scenario: Nothing can show inputs
- **WHEN** no app on the device handles showing an input
- **THEN** Hearth stays on the home screen and shows a brief message
