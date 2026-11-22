# Spec Delta

## Purpose

Gives live TV the same one-press access as HDMI inputs: a column on the right of the home screen with the antenna/cable tuner, the TV's guide and recently used channels.

## ADDED Requirements

### Requirement: Live TV column
When the TV has a tuner input, the home screen SHALL show a column on the right, mirroring the inputs column, headed "Live TV". It SHALL contain a Live TV card named after the tuner input (e.g. "Cable/Antenna"), a Guide card when the TV has a programme guide app, and up to 4 channel cards. With no tuner, the column SHALL NOT be shown.

#### Scenario: TV with a tuner
- **WHEN** the TV reports an antenna/cable tuner input and has Sony's guide app
- **THEN** the right column shows Live TV (Cable/Antenna), Guide, and up to four channels

#### Scenario: No tuner
- **WHEN** the device has no tuner input
- **THEN** no Live TV column is drawn and the apps keep their centred layout

### Requirement: Channels and recents
Channel cards SHALL appear only when the TV lets Hearth read its channel list. They SHALL show channels Hearth opened most recently first, then the rest by channel number, with the channel name as the title and its number underneath. Recents SHALL be remembered on the device only.

#### Scenario: Recently opened channel first
- **WHEN** the viewer opens 11.1 KTTV from the column and later returns to Home
- **THEN** KTTV is the first channel card

#### Scenario: Channels not readable
- **WHEN** the TV refuses Hearth access to its channel list
- **THEN** the column shows Live TV and Guide only

### Requirement: Opening live TV
Selecting a card SHALL open it in the TV's own TV app: the tuner (falling back to launching the TV app), the guide, or the specific channel. If nothing can open it, Hearth SHALL stay on screen and show a short message.

#### Scenario: Open a channel
- **WHEN** the viewer selects KABC 7.1
- **THEN** the TV's TV app shows channel 7.1, and Home returns to Hearth
