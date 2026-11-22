# live-tv-probe Specification

## Purpose

A read-only check on the settings page that shows whether Hearth can see the TV's antenna channels, to decide how live TV and recents can be built.

## Requirements

### Requirement: Live TV check
The settings page SHALL offer a Live TV check that lists the TV's tuner inputs, the number of channels Hearth can read for each, and up to 8 example channels (number and name). If reading is refused, it SHALL say so. The check SHALL only read: it SHALL NOT tune, play, or store anything.

#### Scenario: Channels readable
- **WHEN** the viewer runs the check on a TV whose tuner has scanned channels that Hearth may read
- **THEN** the result shows the tuner's name, the channel count, and example channels such as "7.1 KABC"

#### Scenario: Reading refused
- **WHEN** the system refuses Hearth access to the channel list
- **THEN** the result says access was refused, and Hearth keeps working normally

#### Scenario: No tuner
- **WHEN** the device has no tuner input
- **THEN** the result says no tuner was found
