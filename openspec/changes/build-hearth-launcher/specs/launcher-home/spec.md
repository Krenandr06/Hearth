# Spec Delta

## Purpose

Defines Hearth as the Google TV home screen: how it is selected as the home app, how the curated set of apps is shown and launched, and how the viewer edits that set with the remote alone.

## ADDED Requirements

### Requirement: Hearth is a selectable home app
The system SHALL register Hearth as a home (launcher) app so the device can use it as the default home screen, and SHALL show the Hearth home screen whenever the Home action is invoked.

#### Scenario: Home button returns to Hearth
- **WHEN** Hearth is the default home app and the viewer presses the remote's Home button from any other app
- **THEN** the Hearth home screen is shown

#### Scenario: Repeated launches reuse one instance
- **WHEN** the home screen is already open and Home is invoked again
- **THEN** the existing home screen is brought forward and no second copy is created

### Requirement: Curated app rows
The home screen SHALL show installed apps arranged in rows, and SHALL show only the apps the viewer has not hidden. On first run, every launchable TV app SHALL be visible.

#### Scenario: First run shows launchable apps
- **WHEN** Hearth starts with no saved layout
- **THEN** every installed app that can be launched from a TV launcher appears in the apps row

#### Scenario: Hidden apps are not shown
- **WHEN** the viewer has hidden an app
- **THEN** that app does not appear on the home screen

### Requirement: Launching apps
Selecting an app tile SHALL launch that app. If the app cannot be launched, Hearth SHALL stay on the home screen and show a brief message.

#### Scenario: Launch succeeds
- **WHEN** the viewer selects an app tile
- **THEN** the app opens in the foreground

#### Scenario: Launch fails
- **WHEN** the viewer selects an app that was removed or cannot start
- **THEN** Hearth remains on the home screen, shows a short message, and removes the app if it is no longer installed

### Requirement: App list stays current
Hearth SHALL reflect app installs, removals, and updates without a restart.

#### Scenario: App installed while Hearth is running
- **WHEN** a new TV app is installed
- **THEN** it appears on the home screen within 3 seconds

#### Scenario: App uninstalled while Hearth is running
- **WHEN** an app is uninstalled
- **THEN** it disappears from the home screen within 3 seconds and its saved position is discarded

### Requirement: Long-press edit mode
Holding the remote's Select button on an app tile SHALL enter edit mode, in which the viewer can hide the app, pin it, and move it among rows and positions using the D-pad. Back SHALL leave edit mode.

#### Scenario: Enter edit mode
- **WHEN** the viewer holds Select on an app tile
- **THEN** the tile shows an edit state and edit actions (hide, pin, move) become available

#### Scenario: Reorder with the D-pad
- **WHEN** the viewer is in edit mode and presses a D-pad direction on the lifted tile
- **THEN** the tile moves one position in that direction and the other tiles shift to make room

#### Scenario: Leave edit mode
- **WHEN** the viewer presses Back in edit mode
- **THEN** edit mode ends and the new layout is kept

### Requirement: Layout persists locally
The viewer's layout (hidden, pinned, and ordered apps) SHALL persist across Hearth restarts and device reboots, and SHALL be stored only on the device.

#### Scenario: Layout survives reboot
- **WHEN** the viewer reorders apps and the device reboots
- **THEN** the home screen shows the same order after Hearth starts

### Requirement: Settings button
The home screen SHALL show a settings button at its top-right corner, reachable with the D-pad, that opens the settings screen.

#### Scenario: Reach the button
- **WHEN** focus is on the top row and the viewer presses Up
- **THEN** focus moves to the settings button

#### Scenario: Button always present
- **WHEN** the home screen is shown with any layout, including no visible apps
- **THEN** the settings button is shown so the viewer can always recover the layout

### Requirement: Pinned apps stay first
Pinned apps SHALL appear before unpinned apps in the apps row, in the viewer's chosen order.

#### Scenario: Pin an app
- **WHEN** the viewer pins an app
- **THEN** it moves to the pinned group at the start of the row
