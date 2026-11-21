# Spec Delta

## Purpose

Defines Hearth's privacy and speed guarantees: it is local-only and ad-free, and it stays small and fast enough to be a launcher the viewer never waits on.

## ADDED Requirements

### Requirement: No network access
Hearth SHALL NOT declare the permission to access the internet, and SHALL NOT make network connections.

#### Scenario: Manifest check
- **WHEN** the release build's merged manifest is inspected
- **THEN** it does not request the internet permission

### Requirement: No ads or tracking
Hearth SHALL NOT show advertising, sponsored content, recommendations from outside the device, or send analytics or crash reports off the device.

#### Scenario: Home content
- **WHEN** the home screen is inspected
- **THEN** every item on it is an installed app, an HDMI input, or the live TV entry

### Requirement: Minimal permissions
Hearth SHALL request only the permissions required for its features, and SHALL NOT request privileged or signature permissions.

#### Scenario: Permission review
- **WHEN** the merged manifest is inspected
- **THEN** every permission is justified by a listed feature and none is privileged or signature-level

#### Scenario: Settings and default-launcher guidance
- **WHEN** the settings screen checks or guides the default launcher
- **THEN** it works without any additional permission and sends no data off the device

### Requirement: Fast start
On the target Google TV, the home screen SHALL be interactive within 1.5 seconds of a cold start and within 500 ms of being brought forward while running.

#### Scenario: Cold start
- **WHEN** Hearth's process is not running and the viewer presses Home
- **THEN** the home screen accepts input within 1.5 seconds

#### Scenario: Warm return
- **WHEN** Hearth is running in the background and the viewer presses Home
- **THEN** the home screen accepts input within 500 ms

### Requirement: Small and lean
The release build SHALL be minified and shrunk, and SHALL NOT depend on an image-loading library, a database, or a dependency-injection framework.

#### Scenario: Release build
- **WHEN** the release APK is built
- **THEN** code shrinking and optimization are enabled and the APK is no larger than 15 MB

### Requirement: Always responsive
The interface SHALL stay responsive while the app list refreshes or inputs change, and SHALL NOT block the main thread for more than 100 ms on any remote key press.

#### Scenario: Refresh during navigation
- **WHEN** an app is installed while the viewer is moving focus
- **THEN** focus movement stays smooth and no input is dropped
