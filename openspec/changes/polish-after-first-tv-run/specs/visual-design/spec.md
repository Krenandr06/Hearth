# Spec Delta

## MODIFIED Requirements

### Requirement: Focus lift
The focused tile SHALL scale up by about 18 percent with a deep soft shadow and a thin white ring, and the app's name SHALL appear beneath it in a bold face. The change SHALL ease in over about 250–300 ms without visible overshoot, and SHALL reverse when focus leaves. Unfocused tiles SHALL show no name and no motion.

#### Scenario: Focus moves
- **WHEN** focus moves from YouTube to Netflix
- **THEN** YouTube settles back to normal size and loses its ring and label while Netflix lifts, gains the ring, and shows "Netflix"

### Requirement: Top shelf backdrop
The focused app's logo SHALL be part of the background, with no card, frame or shadow. It SHALL be trimmed out of the app's banner and drawn as large as fits, without cropping the logo, in the area from the top of the screen down to the top of the favourites row, across the content width, sitting just above the row. It SHALL shrink only as far as needed to stay clear of the clock and settings icon. Its edges SHALL fade softly into a blurred copy of the banner that fills the whole background, so its colours bleed into the rest of the screen, darkening towards the bottom so the tiles stay readable. Both SHALL cross-fade (about 350 ms) when focus changes, and the logo SHALL drift up and fade out as the grid scrolls into view.

#### Scenario: Wide logo fills the width
- **WHEN** an app whose banner holds a wide wordmark (e.g. YouTube) is focused
- **THEN** the logo spans most of the content width and its top stays at or below the top of the screen area, its bottom just above the favourites row, and it does not run under the clock

#### Scenario: Backdrop follows focus
- **WHEN** focus moves from Netflix to Spotify
- **THEN** the shelf cross-fades from Netflix's logo to Spotify's, and the background colour shifts from Netflix red to Spotify's colours
