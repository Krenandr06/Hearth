# Spec Delta

## MODIFIED Requirements

### Requirement: Focus lift
The focused tile SHALL scale up by about 18 percent with a deep soft shadow and a thin white ring, and the app's name SHALL appear beneath it in a bold face. The change SHALL ease in over about 250–300 ms without visible overshoot, and SHALL reverse when focus leaves. Unfocused tiles SHALL show no name and no motion.

#### Scenario: Focus moves
- **WHEN** focus moves from YouTube to Netflix
- **THEN** YouTube settles back to normal size and loses its ring and label while Netflix lifts, gains the ring, and shows "Netflix"

### Requirement: Top shelf backdrop
The focused app's banner SHALL be the background, edge to edge (Apple TV style), with no card, frame or cut-out. It SHALL be scaled and positioned so its logo sits centred in the band from the top of the screen to the favourites row, as large as fits there, and clear of the clock and settings icon. Where the banner does not reach a screen edge, its own edge colour SHALL continue, so no seam shows. It SHALL be sharp throughout that band and dissolve, below it, into a light and then a heavy blur of itself behind the rest of the apps, darkening toward the bottom so the tiles stay readable. It SHALL cross-fade (about 350 ms) between apps, drift a few pixels toward the focused tile, and scroll away with the page, leaving only the blurred colour behind the grid. Apps without a banner SHALL show their icon, large, on a gradient of its colour, in the same way.

#### Scenario: Backdrop follows focus
- **WHEN** focus moves from Netflix to Spotify
- **THEN** the background cross-fades from Netflix's banner to Spotify's, with Spotify's logo crisp above the favourites row and its colours filling the screen

#### Scenario: Wide logo fills the width
- **WHEN** an app whose banner holds a wide wordmark (e.g. YouTube) is focused
- **THEN** the wordmark spans most of the content width above the favourites row and does not run under the clock

#### Scenario: No seams
- **WHEN** any app is focused, and while the background drifts or scrolls
- **THEN** no edge, box or border of the artwork is visible anywhere on screen

## ADDED Requirements

### Requirement: Transitions to and from apps
Opening an app or input from Hearth SHALL begin with the selected tile (or input card) giving a short pop as the app zooms open from it. Returning to Hearth from an app or input SHALL settle the home screen into place (fading up from slightly larger over about 400 ms), with the tile the viewer left from easing back to its focused size. Returning SHALL NOT rebuild the home screen unless an app was installed, removed or changed, or the layout changed, so the transition stays smooth.

#### Scenario: Back from an app
- **WHEN** the viewer opens Netflix from its tile and then presses Home
- **THEN** the home screen settles in and the Netflix tile, still focused, eases from slightly larger back to its focused size

#### Scenario: Nothing changed
- **WHEN** the viewer returns from an app and no app was installed or removed meanwhile
- **THEN** the tiles are not reloaded or rebound
