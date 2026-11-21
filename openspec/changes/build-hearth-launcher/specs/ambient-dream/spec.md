# Spec Delta

## Purpose

Defines Hearth's screensaver, a system-level ambient mode that shows a clock and generative color visuals using only local resources.

## ADDED Requirements

### Requirement: Selectable system screensaver
Hearth SHALL provide a screensaver that the viewer can choose in the system's screensaver settings and that the system starts after its normal idle time.

#### Scenario: Appears as a choice
- **WHEN** the viewer opens the device's screensaver settings
- **THEN** Hearth's ambient screensaver is listed as an option

#### Scenario: Starts on idle
- **WHEN** Hearth's screensaver is selected and the device is idle for the system's screensaver delay
- **THEN** the ambient screen is shown

### Requirement: Ambient visuals and clock
The ambient screen SHALL show slowly moving color fills in the Hearth palette and the current time.

#### Scenario: Ambient screen content
- **WHEN** the ambient screen is shown
- **THEN** it displays animated color fills and the current time, updated each minute

### Requirement: Follows ambient settings
The ambient screen SHALL use the ambient mood and motion level chosen in settings.

#### Scenario: Fixed accent in the screensaver
- **WHEN** a fixed accent is chosen in settings and the screensaver starts
- **THEN** the screensaver's color fills use that accent

### Requirement: Burn-in protection
The clock SHALL change position periodically, and brightness SHALL stay low enough to avoid static bright regions.

#### Scenario: Clock drift
- **WHEN** the ambient screen has been shown for 5 minutes
- **THEN** the clock has moved to a different position at least once

### Requirement: Any key dismisses
Any remote key press SHALL dismiss the ambient screen and return to the previous screen.

#### Scenario: Dismiss
- **WHEN** the viewer presses any remote key during ambient mode
- **THEN** the ambient screen ends and the previous screen is shown

### Requirement: Fully local
The ambient screen SHALL work with no network access and SHALL NOT fetch any content.

#### Scenario: Offline
- **WHEN** the device has no network connection
- **THEN** the ambient screen works exactly as when connected
