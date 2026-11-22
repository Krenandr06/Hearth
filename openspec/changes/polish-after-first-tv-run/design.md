# Design

## Context

Feedback from the first run on the BRAVIA (see proposal). The main specs already include `rewrite-simple-home` and `add-inputs-rail`. The target is still API 28, so there's no `RenderEffect` blur.

## Decisions

1. **Move repeats**: in move mode, `repeatCount > 0` events are dropped unless 350 ms have passed since the last step. Navigation keeps its existing scroll-aware throttle.
2. **Focus emphasis**: `FOCUS_SCALE` 1.12 → 1.18, `translationZ` 14 → 22 dp, and a ring drawn by a foreground `GradientDrawable` stroke (2.5 dp, white 90%) on `TileFrame`, whose alpha animates with focus. The label becomes `sans-serif` bold at 16 sp.
3. **Timing**: the focus spring stiffness 1500 → 500 and damping 0.8 → 0.9 (settles in about 280 ms, no visible overshoot). Label fade 150 → 250 ms, backdrop 250 → 350 ms, input cards 150 → 250 ms, menu fade-in 200 ms. Scrolling: `smoothScrollBy(dx, dy, PathInterpolator(0.25, 0.1, 0.25, 1), 420 ms)` instead of the default fling-like curve.
4. **Shelf**:
   - A sharp **hero** `ImageView` (16:9, rounded 16 dp, elevated) sits in the shelf area over the content column.
   - `BannerLoader.loadHero()` decodes only the focused app's banner at hero size into a tiny 3-entry cache, so memory stays bounded (about 1.3 MB each). Apps without a banner show their icon on their colour.
   - The blurred backdrop layers now cover the whole screen. A gradient (top 15% black → middle 55% base → bottom 90% base) keeps the grid readable while the colour bleeds through.
   - The hero and backdrop cross-fade together.
5. **Layout**: `shelf_height` 232 → 212 dp (the hero is 168 dp tall, sitting above the top row). `section_gap` 18 → 56 dp, about 3× the row gap. The top-row band starts about 20 dp higher than before.
6. **Glass sidebar**:
   - A `LinearLayout` the full height of the screen (safe margins top and bottom), 112 dp wide, with rounded 22 dp corners.
   - Its background is a layer list: a 10% white fill, a top-to-bottom sheen (8% → 2% white), and a 1 dp, 22% white stroke. On API 28 it isn't a true blur: the full-screen colour bleed behind it makes it read as frosted glass.
   - Cards are 44 dp tall, 13 sp name, 11 sp device, 6% white fill. Focused cards are white with dark text and scale 1.06.
   - `content_start` = 48 + 112 + 18 = 178 dp.

## Risks / Trade-offs

- [A sharper hero means more memory] → one hero bitmap at a time plus a 3-entry cache; measure PSS on the emulator and the TV.
- [A 350 ms step pace may feel slow for long moves] → rows are at most 5 apart; Up/Down in the grid still move a whole row per step.
