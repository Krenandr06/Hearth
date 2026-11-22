# Spec Delta

## MODIFIED Requirements

### Requirement: Focus lift
The focused tile SHALL scale up by about 18 percent with a deep soft shadow and a thin white ring, and the app's name SHALL appear beneath it in a bold face. The change SHALL ease in over about 250–300 ms without visible overshoot, and SHALL reverse when focus leaves. Unfocused tiles SHALL show no name and no motion.

#### Scenario: Focus moves
- **WHEN** focus moves from YouTube to Netflix
- **THEN** YouTube settles back to normal size and loses its ring and label while Netflix lifts, gains the ring, and shows "Netflix"

### Requirement: Top shelf backdrop
The focused app's banner SHALL be part of the background: drawn large and sharp across the top, above the top row, with no card, frame or shadow, so its logo is prominent. Its edges SHALL fade softly into a blurred copy of the same artwork that fills the whole background, so the logo's colours bleed into the rest of the screen, darkening towards the bottom so the tiles stay readable. Both SHALL cross-fade (about 350 ms) when focus changes. The logo SHALL drift up and fade out as the grid scrolls into view.

#### Scenario: Backdrop follows focus
- **WHEN** focus moves from Netflix to Spotify
- **THEN** the shelf cross-fades from Netflix's logo to Spotify's, and the background colour shifts from Netflix red to Spotify's colours
