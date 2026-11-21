# Spec Delta

## Purpose

Defines Hearth's settings screen: a small, remote-only place to choose which apps show, how much motion and which ambient mood Hearth uses, to get help making Hearth the default launcher, and to revert everything to defaults.

## ADDED Requirements

### Requirement: Open and close settings
Selecting the settings button on the home screen SHALL open the settings screen, and Back SHALL return to the home screen with the button focused.

#### Scenario: Open settings
- **WHEN** the viewer selects the settings button at the top-right of the home screen
- **THEN** the settings screen is shown

#### Scenario: Close settings
- **WHEN** the viewer presses Back on the settings screen
- **THEN** the home screen is shown and the settings button has focus

### Requirement: Everything reachable by remote
Every setting SHALL be reachable and changeable with the D-pad, Select, and Back alone, and a change SHALL take effect immediately, visible behind or beside the control.

#### Scenario: Change a setting
- **WHEN** the viewer changes a setting with Select
- **THEN** the change is visible on screen at once without leaving settings

### Requirement: Look
Settings SHALL offer a small set of named looks (Hearth, Calm, Minimal), each setting motion level and ambient color together in one step, and SHALL mark the active look. Hearth SHALL use the lower of the look's motion level and the system animation scale, so a system setting of off always wins. The look SHALL apply to the home screen and the screensaver.

#### Scenario: Apply a look
- **WHEN** the viewer selects a look
- **THEN** motion and ambient color change at once and that look is marked active

#### Scenario: System animation off
- **WHEN** the system animation scale is 0 and the viewer has chosen the Hearth look
- **THEN** Hearth behaves as if motion were Off

### Requirement: Hidden apps
Apps are hidden and shown from long-press edit mode. When any apps are hidden, settings SHALL offer one action that shows them all again, and SHALL NOT show that action when none are hidden.

#### Scenario: Show hidden apps
- **WHEN** apps are hidden and the viewer selects "Show hidden apps"
- **THEN** every app appears on the home screen again

### Requirement: Make Hearth the home screen
Settings SHALL show whether Hearth is currently the device's home app. If it is not, selecting the action SHALL ask the system to switch (the platform's home-role prompt, launched from the Activity) when the device offers it; otherwise it SHALL open the system's home-app settings if available, and otherwise show the steps for Google TV. Hearth SHALL NOT claim it can change the home app without the system's confirmation.

#### Scenario: Hearth is the home app
- **WHEN** Hearth is the current home app
- **THEN** settings shows that it is on and no action is needed

#### Scenario: The device offers the home-role prompt
- **WHEN** Hearth is not the home app and the viewer selects the action
- **THEN** the system's "set as default home app" prompt appears

#### Scenario: No system support
- **WHEN** neither the prompt nor a system settings page is available
- **THEN** settings shows the step-by-step instructions

#### Scenario: Re-check on return
- **WHEN** the viewer returns to Hearth after the prompt or system settings
- **THEN** the status is checked again and updated

### Requirement: Reset Hearth
Settings SHALL provide one reset action that returns the look to Hearth and the layout to default (all apps shown, unpinned, default order). It SHALL ask for confirmation with Cancel preselected.

#### Scenario: Reset
- **WHEN** the viewer confirms the reset
- **THEN** the look is Hearth and the layout is the default

#### Scenario: Cancel
- **WHEN** the viewer cancels at the confirmation
- **THEN** nothing changes

### Requirement: Settings persist locally
Settings SHALL persist across restarts and reboots, SHALL be stored only on the device, and SHALL fall back to defaults if the saved data cannot be read.

#### Scenario: Survives reboot
- **WHEN** the viewer sets motion to Reduced and the device reboots
- **THEN** motion is still Reduced after Hearth starts

#### Scenario: Corrupt data
- **WHEN** the saved settings cannot be read
- **THEN** Hearth starts with default settings and shows no error screen
