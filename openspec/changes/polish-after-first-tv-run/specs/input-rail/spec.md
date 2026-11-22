# Spec Delta

## MODIFIED Requirements

### Requirement: Labelled input cards
Inputs SHALL be shown in a slim, full-height glass sidebar on the left (translucent, with a light edge), under an "Inputs" heading. Each input SHALL be a small card with its name always visible (and the device name beneath when known). The focused card SHALL turn white and lift slightly. The sidebar SHALL take room only when there are inputs; otherwise the apps use the full width.

#### Scenario: Entering the rail
- **WHEN** the viewer presses Left from the first column
- **THEN** the nearest-used input card is focused, and every card's name stays readable

#### Scenario: No inputs, no column
- **WHEN** the TV reports no HDMI inputs
- **THEN** the apps start at the normal left margin

#### Scenario: Full height
- **WHEN** the TV reports HDMI inputs
- **THEN** the sidebar runs from the top safe margin to the bottom safe margin, whatever the number of inputs
