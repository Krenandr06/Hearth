# launcher-home Specification

## Purpose

Defines Hearth as the TV's home screen: how it registers as a home app, which installed apps it shows and where, how it launches them, and how it keeps the list current.

## Requirements

### Requirement: Hearth is a selectable home app
Hearth SHALL register a single activity as both a home app and a TV-launcher entry, and SHALL keep one instance of that screen, bringing it forward whenever Home is invoked.

#### Scenario: Home returns to Hearth
- **WHEN** Hearth is the default home app and the viewer presses Home inside another app
- **THEN** the Hearth home screen is shown

#### Scenario: One instance only
- **WHEN** the home screen is already showing and Home is invoked again
- **THEN** no second copy of the home screen is created

### Requirement: Installed TV apps are shown
The home screen SHALL show every installed app that has a TV-launcher or regular launcher entry, except Hearth itself and apps the viewer has hidden, each app once.

#### Scenario: First run
- **WHEN** Hearth starts with no saved layout
- **THEN** every launchable installed app appears exactly once, sorted by name

#### Scenario: App with both TV and phone entries
- **WHEN** an app declares both a TV-launcher entry and a regular launcher entry
- **THEN** it appears once and opens its TV-launcher entry

### Requirement: Top row and grid
The home screen SHALL show a top row of up to 5 favourite apps above a grid of all remaining visible apps. On first run the top row SHALL hold up to the first 5 apps of a built-in preference list that are installed (for example Netflix, YouTube, Prime Video, Disney+, Spotify).

#### Scenario: Default top row
- **WHEN** Hearth starts with no saved layout and Netflix and YouTube are installed
- **THEN** Netflix and YouTube are in the top row and do not also appear in the grid

#### Scenario: Top row is capped
- **WHEN** the top row already holds 5 apps
- **THEN** a sixth app cannot be added to it

### Requirement: Launching apps
Selecting an app tile SHALL start that app's TV-launcher entry, or its regular launcher entry if it has no TV entry. If neither can start, Hearth SHALL stay on the home screen and show a short message.

#### Scenario: Launch succeeds
- **WHEN** the viewer selects the Netflix tile
- **THEN** Netflix opens in the foreground

#### Scenario: Launch fails
- **WHEN** the selected app can no longer be started
- **THEN** Hearth stays on the home screen and shows a brief message

### Requirement: App list stays current
Hearth SHALL reflect app installs, removals, updates, and enable/disable changes while running, without a restart.

#### Scenario: App installed
- **WHEN** a TV app that Hearth has never shown is installed while Hearth is running
- **THEN** it appears at the end of the grid within 3 seconds of Hearth next being visible

#### Scenario: App reinstalled or updated
- **WHEN** an app Hearth already placed is reinstalled, or briefly disappears while it updates
- **THEN** it returns to its previous place rather than the end of the grid

#### Scenario: App removed
- **WHEN** an app is uninstalled or disabled
- **THEN** it disappears from the home screen, and from the top row if it was there

### Requirement: Settings icon is always present
The top-right corner SHALL show a settings (gear) icon to the right of the clock. It SHALL always be shown and focusable, even when every app is hidden.

#### Scenario: Everything hidden
- **WHEN** the viewer has hidden every app
- **THEN** the gear icon is still shown and has focus
