# Spec Delta

## MODIFIED Requirements

### Requirement: Labelled input cards
Inputs SHALL be shown as separate frosted "haze" cards (translucent, with a light edge, with no panel around them) in a column close to the left edge of the screen, under an "Inputs" heading. Each card SHALL show its name (and the device name beneath when known) and rest angled in perspective, turned toward the apps. The focused card SHALL swing flat, lift slightly and brighten, without turning solid white. The column SHALL take room only when there are inputs.

#### Scenario: Entering the rail
- **WHEN** the viewer presses Left from the first column
- **THEN** the nearest-used input card is focused, swings flat, and every card's name stays readable

#### Scenario: No inputs, no column
- **WHEN** the TV reports no HDMI inputs and no Live TV column is shown
- **THEN** the apps start at the normal left margin

#### Scenario: Full height
- **WHEN** the TV reports HDMI inputs
- **THEN** the cards sit in a column centred vertically between the top and bottom safe margins, whatever the number of inputs
