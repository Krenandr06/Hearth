# Spec Delta

## REMOVED Requirements

### Requirement: Settings tile is always present
**Reason**: Settings moves to an icon in the top-right corner next to the clock.
**Migration**: Use the gear icon (Up from the top row). See "Settings icon is always present".

## ADDED Requirements

### Requirement: Settings icon is always present
The top-right corner SHALL show a settings (gear) icon to the right of the clock. It SHALL always be shown and focusable, even when every app is hidden.

#### Scenario: Everything hidden
- **WHEN** the viewer has hidden every app
- **THEN** the gear icon is still shown and has focus
