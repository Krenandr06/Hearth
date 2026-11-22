# Spec Delta

## MODIFIED Requirements

### Requirement: Top row and grid
The home screen SHALL show a top row of up to 5 favourite apps above a grid of all remaining visible apps. The top row SHALL sit higher on the screen, set apart from the grid by a clearly larger gap than the gap between grid rows. On first run the top row SHALL hold up to the first 5 apps of a built-in preference list that are installed (for example Netflix, YouTube, Prime Video, Disney+, Spotify).

#### Scenario: Default top row
- **WHEN** Hearth starts with no saved layout and Netflix and YouTube are installed
- **THEN** Netflix and YouTube are in the top row and do not also appear in the grid

#### Scenario: Top row is capped
- **WHEN** the top row already holds 5 apps
- **THEN** a sixth app cannot be added to it

#### Scenario: Top row reads as its own group
- **WHEN** the home screen is at rest at the top
- **THEN** the space between the top row and the first grid row is at least twice the space between grid rows
