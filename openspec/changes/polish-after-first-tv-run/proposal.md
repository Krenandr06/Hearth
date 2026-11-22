# Proposal

## Why

The first run on the BRAVIA felt good, and also showed what to improve. On the Sony remote, Move ran a tile to the end of its row (the remote sends key repeats for a short press). The blurred backdrop hid the logo. The focused app didn't stand out enough. Motion felt a bit quick. The top row blended into the grid. The inputs looked heavier than the rest of the screen.

## What Changes

- **Move fix**: one step per press in move mode. Holding a direction steps at a steady pace (about 3 per second) instead of running to the end.
- **Focused app more pronounced**: a bigger lift (about 18%), a deeper shadow, a thin white ring around the tile, and a bolder name.
- **Smoother, slightly slower motion**: focus, labels, backdrop, input cards, menus and scrolling each take about 100 ms longer, with an ease-out curve and no snapping.
- **Top row stands apart**: it sits higher, with a clear gap before the rest of the apps.
- **Logo as the background (full-bleed)**: the focused app's whole banner fills the screen edge to edge, positioned so its logo sits crisp in the band above the favourites. Below that it dissolves into its own blur behind the apps, the way Apple TV does, with a slight drift toward the focused tile. (Revised after review; earlier tries were a card, then a trimmed logo.)
- **Settings over Home**: a Back control, and opening it fades the screen dark while the glass panel rises (in the same window, so it doesn't stutter).
- **Apple TV-style transitions into and out of apps**: the tile pops as the app zooms open from it, and on return the home screen settles back in while that tile eases back to size. Returning no longer rebuilds the screen unless something changed.
- **Emulator**: debug-build stand-in HDMI inputs mirror what the BRAVIA reports (HDMI 1 with UBP-X700, HDMI 2, HDMI 3/ARC, HDMI 4), and selecting one opens a stand-in picture screen.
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
