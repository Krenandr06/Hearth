# Design

## Decisions

1. **`SideColumn`** replaces `InputRail` and serves both sides; `mirror` flips the angle and pivot. Cards are `item_side_card` with a `haze_card` selector background (12% white fill, a top sheen and a 1 dp, 25% white edge; focused: 25% fill and a 70% white edge). The text stays white in both states.
   - Resting: `rotationY` ±30° about the outer edge, `cameraDistance` 4200 dp (visible but not fisheye), alpha 0.82.
   - Focused: `rotationY` 0, scale 1.06, `translationZ` 8 dp, alpha 1, over 310 ms with `Motion.EASE`.
2. **Symmetric layout**: the list padding is `content_side` (20 + 108 + 14 dp) on both sides whenever either column has cards, and `safe_h` otherwise. The background's `SceneFit` content box is the list's padded area, so the logo is centred on the screen.
3. **`LiveSource`**:
   - The tuner is the first visible `TYPE_TUNER` input (or a Sony `TYPE_OTHER` whose id contains "tuner").
   - The guide is `com.sony.dtv.tvxlauncher.programguide`'s launch intent.
   - Channels come from `TvContract.buildChannelsUriForInput(tuner)` on a background thread, refreshed in `onStart`. A `SecurityException` means no channel cards.
   - `LiveRules` (pure, tested) orders channels with recents first, then by major/minor number. Recents (≤ 8 ids) live in the `live` shared preferences.
   - Opening uses `ACTION_VIEW`: the channel URI for a channel, the channels-for-input URI for the tuner (falling back to launching `com.sony.dtv.tvx`), and the guide's launch intent. All are handed off, exactly like the HDMI cards.
4. **Focus**: a `LIVE` section in `FocusPolicy`. Right at the end of a top or grid row goes to the last-used live entry; Left returns to `lastContent`.
5. **Debug**: `DevLive` stand-ins (Cable/Antenna, Guide, KCBS 2.1, KNBC 4.1, KABC 7.1, KTTV 11.1, KCOP 13.1) open `DevInputActivity`.

## Risks / Trade-offs

- [Narrower apps area: tiles are about 117 dp instead of 144 dp at 1080p when the columns are shown] → this is the price of balance. Columns only take room when they have cards.
- [Sony's TV app may not accept the channels-for-input or channel URIs from a third-party app] → the fallback launches the TV app, and it is a TV trial check.
