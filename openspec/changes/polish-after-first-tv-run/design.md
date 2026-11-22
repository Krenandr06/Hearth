# Design

## Context

Feedback from the first run on the BRAVIA (see proposal). The main specs already include `rewrite-simple-home` and `add-inputs-rail`. The target is still API 28, so there's no `RenderEffect` blur.

## Decisions

1. **Move repeats**: in move mode, `repeatCount > 0` events are dropped unless 350 ms have passed since the last step. Navigation keeps its existing scroll-aware throttle.
2. **Focus emphasis**: `FOCUS_SCALE` 1.12 → 1.18, `translationZ` 14 → 22 dp, and a ring drawn by a foreground `GradientDrawable` stroke (2.5 dp, white 90%) on `TileFrame`, whose alpha animates with focus. The label becomes `sans-serif` bold at 16 sp.
3. **Timing**: the focus spring stiffness 1500 → 500 and damping 0.8 → 0.9 (settles in about 280 ms, no visible overshoot). Label fade 150 → 250 ms, backdrop 250 → 350 ms, input cards 150 → 250 ms, menu fade-in 200 ms. Scrolling: `smoothScrollBy(dx, dy, PathInterpolator(0.25, 0.1, 0.25, 1), 420 ms)` instead of the default fling-like curve.
4. **Shelf** (revised twice after review: the logo is background, not a card, and it fills the top band):
   - **Trim**: `LogoTrim.bounds()` finds the logo on a 160×90 copy of the banner. A pixel is background if it matches the banner's edge pixel in its own row or column, which handles plain, transparent and gradient backgrounds. The crop keeps a margin (10% / 16%) that becomes the faded edge.
   - **Fit**: `LogoFit.place()` puts it in the box from 16 dp below the top of the screen to 4 dp above the favourites row, across the content width, at its own aspect ratio, sitting on the bottom of the box. It shrinks in 2% steps until it clears the clock and gear (plus 16 dp).
   - **Sharpness**: the banner is fetched at `DENSITY_XXXHIGH` when the app ships hi-res art and is rendered at 960×540 (1280×720 peaked at 85 MB while flicking between apps). Only the trimmed crop is kept.
   - The **hero** `ImageView` has no frame, rounded corners or elevation. Its edges are feathered by `Feather.apply()` at decode time (two `DST_IN` alpha-gradient passes over the crop margin), so the sharp logo dissolves into the blurred copy behind it. It drifts up at half the scroll speed and fades as the grid comes up.
   - `BannerLoader.loadHero()` keeps only the trimmed crops in a 3-entry cache. An early full-size, untrimmed decode pushed PSS to 77 MB and jank to 8% on the emulator. Apps without a banner show their icon on their colour.
   - The blurred backdrop layers now cover the whole screen. A gradient (top 15% black → middle 55% base → bottom 90% base) keeps the grid readable while the colour bleeds through.
   - The hero and backdrop cross-fade together.
5. **Layout**: `shelf_height` 232 → 212 dp (the hero logo is drawn behind and above the top row; its faded lower edge runs under it). `section_gap` 18 → 56 dp, about 3× the row gap. The top-row band starts about 20 dp higher than before.
6. **Glass sidebar**:
   - A `LinearLayout` the full height of the screen (safe margins top and bottom), 112 dp wide, with rounded 22 dp corners.
   - Its background is a layer list: a 10% white fill, a top-to-bottom sheen (8% → 2% white), and a 1 dp, 22% white stroke. On API 28 it isn't a true blur: the full-screen colour bleed behind it makes it read as frosted glass.
   - Cards are 44 dp tall, 13 sp name, 11 sp device, 6% white fill. Focused cards are white with dark text and scale 1.06.
   - `content_start` = 48 + 112 + 18 = 178 dp.

## Risks / Trade-offs

- [A sharper hero means more memory] → one hero bitmap at a time plus a 3-entry cache; measure PSS on the emulator and the TV.
- [A 350 ms step pace may feel slow for long moves] → rows are at most 5 apart; Up/Down in the grid still move a whole row per step.
