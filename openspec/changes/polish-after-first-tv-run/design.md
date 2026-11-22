# Design

## Context

Feedback from the first run on the BRAVIA (see proposal). The main specs already include `rewrite-simple-home` and `add-inputs-rail`. The target is still API 28, so there's no `RenderEffect` blur.

## Decisions

1. **Move repeats**: in move mode, `repeatCount > 0` events are dropped unless 350 ms have passed since the last step. Navigation keeps its existing scroll-aware throttle.
2. **Focus emphasis**: `FOCUS_SCALE` 1.12 → 1.18, `translationZ` 14 → 22 dp, and a ring drawn by a foreground `GradientDrawable` stroke (2.5 dp, white 90%) on `TileFrame`, whose alpha animates with focus. The label becomes `sans-serif` bold at 16 sp.
3. **Timing**: the focus spring stiffness 1500 → 500 and damping 0.8 → 0.9 (settles in about 280 ms, no visible overshoot). Label fade 150 → 250 ms, backdrop 250 → 350 ms, input cards 150 → 250 ms, menu fade-in 200 ms. Scrolling: `smoothScrollBy(dx, dy, PathInterpolator(0.25, 0.1, 0.25, 1), 420 ms)` instead of the default fling-like curve.
4. **Background scene (full-bleed)** (the third design after review; the card and trimmed-logo versions are in git):
   - `BannerLoader.loadScene()` renders the banner at its real pixel size: bitmap width, or 1280 px for layered art, clamped to 960–1920 (`DENSITY_XXXHIGH` art when the app ships it). It also builds a 240×135 and a 64×36 box-blurred copy, and finds the logo's box with `LogoTrim` (as fractions). Two scenes are cached (about 2.2–8 MB each). Decoding only starts once focus has rested for 120 ms, so flicking across a row decodes nothing in between. This kept PSS flat at about 31 MB on the emulator, where it peaked at 84 MB without it.
   - `SceneFit.place()` (pure, unit-tested) starts at full-bleed width and scales between 40% and 110% so the logo fits the band (top of screen → favourites row) and the content width. It centres the logo in the band. If the logo would run under the clock or gear, it lowers it toward the row first, and only then shrinks it.
   - `SceneView` draws three `BitmapShader`s with the same matrix: heavy blur everywhere, light blur faded out 6–36% of the screen below the row, sharp faded out 0–12% below the row. `CLAMP` tiling continues the banner's edge pixels, so there are no seams. The fades are `ComposeShader(bitmap, LinearGradient, DST_IN)`. The view renders into a hardware layer, so it's redrawn only when the scene changes; the cross-fade, drift and scroll just move or fade the layer.
   - The view overhangs the screen (24 dp each side, 240 dp below), so the drift (±10 dp toward the focused tile) and full-speed scrolling never expose an edge. A fixed overlay darkens toward the bottom.
   - Apps without a banner: the icon at 42% of the height, centred on a vertical gradient of its sampled colour. That becomes the sharp layer, and its blurred copies follow.
   - A soft logo is a property of the app's banner file: the logo is drawn large, so low-resolution banners look soft (the emulator's YouTube does). It's checked on the TV.
5. **Layout**: `shelf_height` 232 → 212 dp (the band the logo is centred in). `section_gap` 18 → 56 dp, about 3× the row gap. The top-row band starts about 20 dp higher than before.
6. **Glass sidebar**:
   - A `LinearLayout` the full height of the screen (safe margins top and bottom), 112 dp wide, with rounded 22 dp corners.
   - Its background is a layer list: a 10% white fill, a top-to-bottom sheen (8% → 2% white), and a 1 dp, 22% white stroke. On API 28 it isn't a true blur: the full-screen colour bleed behind it makes it read as frosted glass.
   - Cards are 44 dp tall, 13 sp name, 11 sp device, 6% white fill. Focused cards are white with dark text and scale 1.06.
   - `content_start` = 48 + 112 + 18 = 178 dp.

7. **Settings as an in-window overlay** (`SettingsPanel`, `settings_overlay.xml` included in `activity_main`). It was a translucent activity at first, but creating a window per open cost about 9 janky frames per open/close on the emulator; the overlay costs about 4. The overlay alpha fades the screen dark (300 ms), and the panel rises 18 dp from 0.97 scale with a 60 ms delay. Close reverses in 240 ms, and Home closes it instantly. While it's open, the list, rail and gear can't take focus.
8. **App transitions**: on Select, the tile or card pops ×1.08 in 150 ms, and the app starts with `makeScaleUpAnimation` from the tile. `onRestart` marks a return. In `onResume`, the list, rail and clock/gear start at alpha 0 and ×1.06 (pivot at the screen centre) and ease to normal in 420 ms (`withLayer`). The background eases from ×1.03, and the focused tile or card from ×1.08 of its focused size. `onResume` reloads only when the package watcher flagged a change or the saved layout differs. Re-querying apps and rebinding on every return cost about 9 janky frames per cycle; launch and return now cost about 3, versus about 4 for Android's own window transition with no settle at all.

## Risks / Trade-offs

- [A sharper hero means more memory] → one hero bitmap at a time plus a 3-entry cache; measure PSS on the emulator and the TV.
- [A 350 ms step pace may feel slow for long moves] → rows are at most 5 apart; Up/Down in the grid still move a whole row per step.
