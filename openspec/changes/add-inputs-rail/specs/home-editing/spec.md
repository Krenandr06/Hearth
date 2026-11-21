# Spec Delta

## MODIFIED Requirements

### Requirement: Hold Select opens the tile menu
Holding Select (or pressing Menu) on an app tile SHALL open a small menu for that app with Move, Add to top row or Remove from top row, and Hide. Back SHALL close the menu without changes. Rail entries and the settings icon SHALL NOT open a menu.

#### Scenario: Open and dismiss the menu
- **WHEN** the viewer holds Select on the YouTube tile and then presses Back
- **THEN** the menu appears for YouTube and then closes, and the layout is unchanged

#### Scenario: No menu on the Settings tile
- **WHEN** the viewer holds Select on the settings (gear) icon, which replaces the Settings tile
- **THEN** no tile menu opens

### Requirement: Settings page
The settings icon SHALL open a Hearth settings page offering Hidden apps, Reset layout (with confirmation), Live TV check, Open TV settings (the system settings screen), and the Hearth version. Back SHALL return to the home screen.

#### Scenario: Reset layout
- **WHEN** the viewer chooses Reset layout and confirms
- **THEN** hidden apps are shown again, custom order is cleared, and the top row returns to the first-run default

#### Scenario: Open TV settings
- **WHEN** the viewer chooses Open TV settings
- **THEN** the TV's system Settings app opens
