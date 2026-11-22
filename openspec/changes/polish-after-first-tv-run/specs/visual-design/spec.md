# Spec Delta

## MODIFIED Requirements

### Requirement: Focus lift
The focused tile SHALL scale up by about 18 percent with a deep soft shadow and a thin white ring, and the app's name SHALL appear beneath it in a bold face. The change SHALL ease in over about 250–300 ms without visible overshoot, and SHALL reverse when focus leaves. Unfocused tiles SHALL show no name and no motion.

#### Scenario: Focus moves
- **WHEN** focus moves from YouTube to Netflix
- **THEN** YouTube settles back to normal size and loses its ring and label while Netflix lifts, gains the ring, and shows "Netflix"

### Requirement: Top shelf backdrop
The top shelf SHALL show the focused app's banner sharp and large, so its logo is clearly readable. A blurred copy of the same artwork SHALL fill the whole background behind the screen, so the app's colours bleed into it, darkening towards the bottom so the tiles stay readable. Both SHALL cross-fade (about 350 ms) when focus changes.

#### Scenario: Backdrop follows focus
- **WHEN** focus moves from Netflix to Spotify
- **THEN** the shelf cross-fades from Netflix's logo to Spotify's, and the background colour shifts from Netflix red to Spotify's colours
