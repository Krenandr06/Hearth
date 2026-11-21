# Spec Delta

## Purpose

Defines Hearth's visual identity and motion, and the small shared component set every screen is built from, so the app feels cohesive, polished, and original.

## ADDED Requirements

### Requirement: Cool surface with inner warmth
Hearth's palette SHALL use cool, dark base surfaces with a warm inner glow that radiates outward and shifts across the full color spectrum. Color SHALL NOT be tied to any one brand.

#### Scenario: Idle home screen
- **WHEN** the home screen is shown
- **THEN** the background is a cool dark surface with a soft warm glow near its center that drifts slowly

### Requirement: Ambient color fills
The background SHALL tint with a color drawn from the focused item, and SHALL transition smoothly to a new color when focus moves.

#### Scenario: Focus changes
- **WHEN** focus moves to a different tile
- **THEN** the background color fill cross-fades to that tile's color over 300 to 600 ms

### Requirement: Animated focus and transitions
Focus changes, screen changes, and edit-mode changes SHALL be animated, and animation SHALL NOT drop frames on the target device.

#### Scenario: Focus lift
- **WHEN** a tile receives focus
- **THEN** it scales and lifts with an animation and a glow, and returns when focus leaves

### Requirement: Motion levels
Hearth SHALL support Full, Reduced, and Off motion levels, chosen in settings. Reduced SHALL shorten and simplify animation, and Off SHALL show state changes without animation and stop ambient drift. The effective level SHALL be the lower of the chosen level and the system animation scale.

#### Scenario: Animations disabled by the system
- **WHEN** the system animator duration scale is 0
- **THEN** focus and transitions change instantly and all content remains usable

#### Scenario: Reduced level
- **WHEN** the motion level is Reduced
- **THEN** focus changes use shorter, simpler animations and the ambient glow drifts more slowly

### Requirement: Ambient mood follows settings
The ambient background SHALL follow the ambient mood chosen in settings: spectrum drift following the focused item, or a fixed accent.

#### Scenario: Fixed accent
- **WHEN** a fixed accent is chosen
- **THEN** moving focus does not change the background color

### Requirement: Universal components
Every screen SHALL be built from one shared set of components (tile, row, rail entry, overlay message, background) with shared focus, motion, and color behavior, so a change to a component applies everywhere it is used.

#### Scenario: Shared tile behavior
- **WHEN** the tile component's focus style is changed
- **THEN** app tiles, HDMI entries, and the Live entry all show the new style

### Requirement: TV-safe layout and legibility
Content SHALL stay inside a TV-safe margin and text SHALL be readable at 3 meters, with text contrast of at least 4.5:1 against its background.

#### Scenario: Text over ambient fill
- **WHEN** text is drawn over any ambient color fill
- **THEN** its contrast ratio is at least 4.5:1

### Requirement: Original assets
Hearth SHALL NOT use another company's logos, icons, or fonts as part of its own interface. App icons shown for launchable apps are those supplied by the apps themselves.

#### Scenario: Interface assets
- **WHEN** the interface is inspected
- **THEN** all non-app artwork and typography are Hearth's own or openly licensed
