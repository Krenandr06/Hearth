# Spec Delta

## Purpose

Defines the persistent left-side rail that lists the TV's HDMI inputs, shows whether each has a connected source, and lets the viewer switch to one with the remote.

## ADDED Requirements

### Requirement: HDMI rail on the left edge
The home screen SHALL show a vertical rail on the left edge listing every HDMI input the system reports, in a stable order.

#### Scenario: Inputs listed
- **WHEN** the home screen is shown on a TV that reports three HDMI inputs
- **THEN** the rail shows three entries, in the same order each time

#### Scenario: No HDMI inputs
- **WHEN** the system reports no HDMI inputs
- **THEN** the rail is not shown and the rest of the home screen uses the full width

### Requirement: Active and inactive input states
Each rail entry SHALL show an active state when a source device is connected to that input and an inactive state when none is. The two states SHALL be distinguishable by more than color alone. The input currently being viewed SHALL also be marked as selected.

#### Scenario: Source connected
- **WHEN** a device is connected to HDMI 2
- **THEN** the HDMI 2 entry shows the active state

#### Scenario: Nothing connected
- **WHEN** no device is connected to HDMI 3
- **THEN** the HDMI 3 entry shows the inactive state

#### Scenario: State changes live
- **WHEN** a source is plugged in or removed while the home screen is open
- **THEN** that entry changes state within 2 seconds without any viewer action

### Requirement: Switching to an input
Selecting an entry SHALL show that input full screen. Back SHALL return to the home screen. An inactive input SHALL still be selectable.

#### Scenario: Watch an active input
- **WHEN** the viewer selects an active HDMI entry
- **THEN** that input's picture and sound are shown full screen

#### Scenario: Select an inactive input
- **WHEN** the viewer selects an inactive HDMI entry
- **THEN** the input is shown with a "no signal" message instead of a blank screen

#### Scenario: Return home
- **WHEN** the viewer presses Back while viewing an HDMI input
- **THEN** the home screen is shown

### Requirement: Input labels
Each entry SHALL show the input's name as reported by the system, using the viewer's custom label when the system provides one.

#### Scenario: Custom label
- **WHEN** the system reports a custom label "Apple TV" for HDMI 1
- **THEN** the rail shows "Apple TV" for that entry

### Requirement: Rail reachable by remote
The viewer SHALL be able to move focus into the rail with the D-pad Left button from the leftmost home content, and back out with Right.

#### Scenario: Focus the rail
- **WHEN** focus is on the leftmost tile and the viewer presses Left
- **THEN** focus moves to the rail entry nearest that row
