# Spec Delta

## Purpose

Defines how the viewer watches over-the-air live channels, such as local sports, from Hearth, including what happens when the device has no tuner or channel data is not accessible to Hearth.

## ADDED Requirements

### Requirement: Live entry on the home screen
The home screen SHALL provide a Live entry that opens over-the-air live TV.

#### Scenario: Open live TV
- **WHEN** the viewer selects the Live entry on a device with a working tuner
- **THEN** live TV starts playing full screen within 3 seconds

### Requirement: Live TV key
Pressing the remote's Live TV key SHALL open live TV from the home screen or from any Hearth screen.

#### Scenario: Live TV key from home
- **WHEN** the viewer presses the Live TV key on the home screen
- **THEN** live TV opens full screen

### Requirement: Channel changing while watching
While live TV is full screen, channel up and channel down SHALL change channels, and Back SHALL return to the home screen.

#### Scenario: Channel up
- **WHEN** the viewer presses channel up while watching live TV
- **THEN** the next channel is tuned and its name or number is shown briefly

#### Scenario: Return home from live
- **WHEN** the viewer presses Back while watching live TV
- **THEN** the home screen is shown

### Requirement: Remember last channel
Hearth SHALL tune the viewer's most recently watched live channel when live TV opens, when that channel is still available.

#### Scenario: Resume last channel
- **WHEN** the viewer opens live TV after previously watching a channel
- **THEN** that channel is tuned

### Requirement: No tuner or no channels
If the device has no tuner input or no channels, Hearth SHALL show a clear message that says what is missing, and SHALL NOT show a blank or frozen screen.

#### Scenario: Device without a tuner
- **WHEN** the viewer selects Live on a device with no tuner input
- **THEN** a message explains that no live TV tuner was found and the viewer can return home

#### Scenario: Tuner with no channel scan
- **WHEN** a tuner exists but has no scanned channels
- **THEN** a message tells the viewer that channels have not been scanned

### Requirement: Hand-off when channel data is inaccessible
When the system does not let Hearth read the channel list or tune channels directly, Hearth SHALL hand off to the system's live TV experience so the viewer still reaches live TV, and SHALL return to Hearth when the viewer presses Back.

#### Scenario: Channel list not readable
- **WHEN** Hearth cannot read the channel list on the device
- **THEN** selecting Live opens the system live TV app and Back from it returns to the Hearth home screen
