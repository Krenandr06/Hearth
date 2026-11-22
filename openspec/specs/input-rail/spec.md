# input-rail Specification

## Purpose

Lets the viewer see the TV's HDMI inputs, whether a device is connected to each, and switch to one from the home screen with the remote.

## Requirements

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

### Requirement: Labelled input cards
Each input SHALL be shown as a card with its name always visible (and the device name beneath when known), in a column to the left of the apps under an "Inputs" heading, top-aligned with the top row. The focused card SHALL turn white and lift slightly. The column SHALL take room only when there are inputs; otherwise the apps use the full width.

#### Scenario: Entering the rail
- **WHEN** the viewer presses Left from the first column
- **THEN** the nearest-used input card is focused, and every card's name stays readable

#### Scenario: No inputs, no column
- **WHEN** the TV reports no HDMI inputs
- **THEN** the apps start at the normal left margin

### Requirement: Switching to an input
Selecting an entry SHALL ask the TV's own TV app to show that input full screen, whether or not a device is connected. If no app can show it, Hearth SHALL stay on screen and show a short message.

#### Scenario: Watch the Switch
- **WHEN** the viewer selects "Switch"
- **THEN** the TV shows HDMI 2 full screen, and pressing Home returns to Hearth

#### Scenario: Nothing can show inputs
- **WHEN** no app on the device handles showing an input
- **THEN** Hearth stays on the home screen and shows a brief message
