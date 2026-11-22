# Proposal

## Why

The first run on the BRAVIA felt good, and also showed what to improve. On the Sony remote, Move ran a tile to the end of its row (the remote sends key repeats for a short press). The blurred backdrop hid the logo. The focused app didn't stand out enough. Motion felt a bit quick. The top row blended into the grid. The inputs looked heavier than the rest of the screen.

## What Changes

- **Move fix**: one step per press in move mode. Holding a direction steps at a steady pace (about 3 per second) instead of running to the end.
- **Focused app more pronounced**: a bigger lift (about 18%), a deeper shadow, a thin white ring around the tile, and a bolder name.
- **Smoother, slightly slower motion**: focus, labels, backdrop, input cards, menus and scrolling each take about 100 ms longer, with an ease-out curve and no snapping.
- **Top row stands apart**: it sits higher, with a clear gap before the rest of the apps.
- **Logo as the background**: the focused app's banner is drawn large and sharp across the top as part of the background, with no card. Its edges fade into a blurred copy of its colours that fills the whole screen, the way Apple TV does. (Revised after review: it was first a card in the shelf.)
- **Inputs as a slim glass sidebar**: the full height of the screen, translucent with a light edge, holding small labelled cards. It's narrower, so the app tiles get a little room back.
- Seven apps were removed from the TV on request (logged in `docs/tv-changes.md`). There's no code change for that.

## Capabilities

### New Capabilities
<!-- none -->

### Modified Capabilities
- `visual-design`: focus lift, top shelf backdrop.
- `launcher-home`: top row and grid separation.
- `home-editing`: move steps one position per press.
- `input-rail`: full-height glass sidebar with small cards.

## Impact

`HomeAdapter` (focus ring, spring timing), `HomeLayoutManager` (eased scrolling), `MainActivity` (hero logo, move repeat handling, timings), `BannerLoader` (hero-size decode), `InputRail` and its layouts, and dimensions and drawables. Nothing changes on the TV until the user OKs installing the new build.
