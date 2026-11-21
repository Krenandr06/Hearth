# Proposal

## Why

The Sony BRAVIA (Android TV 9, 32-bit, 2 GB RAM) still shows ads through its stock launcher, and the current Hearth build can't run on it: it needs Android 13 (`minSdk 33`), it's built on Compose, and it carries features nobody needs yet (HDMI rail, Live TV, screensaver, themes). This change starts over with one goal: a "buttery simple" home screen in the spirit of Apple TV that runs smoothly on this TV, and nothing more.

## What Changes

- **BREAKING** Remove the current Compose app: home rows, HDMI rail, Live TV screen, ambient `DreamService`, themes/looks, accent sampler, and their tests. The snapshot commit `74f96d8` keeps them.
- **BREAKING** Drop `minSdk` from 33 to 28 and remove Compose. The UI becomes plain Android Views with one `RecyclerView`. The APK contains no native code, so it runs on 32-bit ARM.
- New home screen: a large "top shelf" backdrop that follows focus, a **top row** of up to 5 favourite apps, and below it a grid of every other app as 16:9 banner tiles. A clock sits top-right. There is nothing else: no rows from the internet and no recommendations.
- Apple TV-style focus. The focused tile lifts (scales up, with a shadow) on a short spring, and the app's name appears under it. Everything else stays still.
- Editing with the remote alone. Holding Select opens a small menu: **Move**, **Add to top row / Remove from top row**, **Hide**. Move makes the tile "wiggle" while the D-pad moves it, and Select or Back drops it.
- A fixed **Settings** tile, which can't be hidden, at the end of the grid. It opens a tiny Hearth settings page with these options: show hidden apps, reset layout, open the TV's own Settings, and version.
- Home press while on Hearth scrolls back to the top and focuses the first top-row app. Back on Hearth does nothing, so you never fall out of Home.
- The layout keeps a left-edge slot free, so a later change can add an **inputs rail** (HDMI 1–4 down the left side) without redesigning the screen. The rail itself isn't in this change.
- Keep the `./gradlew check` permission guard (no `INTERNET`, no extra permissions). No `WRITE_SECURE_SETTINGS`, location, notification listener or accessibility service.
- README rewritten with the correct BRAVIA default-launcher steps. A step-by-step, reversible real-TV trial plan is added in `docs/`. It is not executed.
- Remove the superseded `openspec/changes/build-hearth-launcher` change, which git history keeps, so two changes don't both define `launcher-home`.

## Capabilities

### New Capabilities
- `launcher-home`: being a selectable home app, discovering and showing installed TV apps (top row plus grid), launching them, and staying current as apps change.
- `home-editing`: hold-Select menu, moving tiles, top-row membership, hiding apps, the Settings page (restore hidden apps, reset), and local persistence of the layout.
- `remote-input`: D-pad focus movement across top row and grid, Home and Back behaviour on the home screen.
- `visual-design`: the Apple TV-like look: banner tiles, focus lift and title, top-shelf backdrop, clock, a single dark theme, and smooth motion budgets.
- `runtime-constraints`: local-only operation, the permission allow-list, Android 9 / 32-bit compatibility, and memory/startup budgets for a 2 GB TV.

### Modified Capabilities
<!-- None: openspec/specs/ is empty (the old change was never archived). -->

## Impact

- **Code**: `app/src/main/java/com/ST/Hearth/**` is replaced, as are `res/**`, `app/build.gradle.kts` (no Compose, `minSdk 28`, `targetSdk 35`, R8 on in release) and `gradle/libs.versions.toml` (Compose and lifecycle are dropped; `androidx.recyclerview` and `androidx.dynamicanimation` are added). The tests are replaced.
- **Device**: nothing touches the real TV in this change. On the BRAVIA, Home is `com.google.android.tvlauncher` (HOME filter priority 2), and Sony keeps a `FallbackHome`. So Hearth can be made Home only through an approved, reversible ADB trial (see design.md, Migration Plan).
- **Emulator**: verified on AVD `TV_1080p` (Android TV API 36, arm64). Android TV API 28 images exist only for x86, which can't run on Apple Silicon, so API 28 behaviour is covered by `minSdk`/lint checks and by the trial on the TV.
- **Docs**: `README.md` is rewritten and `docs/bravia-trial.md` is added.
