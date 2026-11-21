# Design

## Context

The repo is the unmodified Android Studio TV scaffold: one `MainActivity` showing "Hello Android" in `tv-material`, a placeholder purple theme, `minSdk 33` / `targetSdk 37`, and `Theme.Hearth` parented to `Theme.AppCompat` (the only reason `appcompat` is still a dependency). R8 is explicitly disabled in the release build type. `leanback` is declared `required=false` and the activity has only LAUNCHER and LEANBACK_LAUNCHER filters. See proposal.md for motivation.

Constraints that shape the approach:
- Target is a Google TV (stock launcher is replaced, not co-existing); app is unprivileged and sideloaded.
- No network, no companion app, no ads: the manifest must be provably clean.
- `minSdk 33` means AGSL (`RuntimeShader`) and modern `PackageManager` / `TvInputManager` APIs are always available.

## Goals / Non-Goals

**Goals:**
- A single-activity, single-module app that is fast to start and has few moving parts.
- One small component library (`design-system`) that every screen uses.
- HDMI and live TV working in unprivileged mode, with a clear, honest fallback where the platform blocks us.

**Non-Goals:**
- No companion app, remote control over the network, cloud sync, accounts, or settings sync.
- No recommendation / "continue watching" / content rows from other apps (this is what ad-driven launchers do; Watch Next is out).
- No custom TV input service, EPG, DVR, or recording in v1.
- No Play Store distribution work (sideload only).
- No live thumbnails of HDMI inputs in the rail (not obtainable without privileged APIs).

## Decisions

### D1. One Activity, state-driven screens, no navigation library
`MainActivity` hosts a sealed `Screen` state (`Home`, `Input(id)`, `Live`). Full-screen HDMI and live viewing swap in a `TvView` inside the same Activity, so Home and Back behave predictably and no second Activity can steal HOME. `singleTask` + HOME filter ensures one instance.
*Alternatives:* Navigation-Compose or multiple Activities. Rejected: extra dependency and extra process/task states for three screens.

### D2. Package layout by feature, shared UI at the bottom
```
com.ST.Hearth
  home/      apps list, layout store, edit mode
  inputs/    TvInputManager wrapper, rail, input viewer
  live/      tuner detection, channel handling, hand-off
  ambient/   DreamService + shared ambient drawing
  settings/  settings screen, quick-set looks, default-launcher check
  remote/    key mapping
  ui/        design-system: theme, HearthTile, HearthRow, HearthRailEntry,
             HearthOverlay, HearthBackground, focus + motion helpers
```
Features depend on `ui/`, never on each other. This is how "universal components everywhere" is enforced.

### D3. App list from `PackageManager`, kept in memory
Query activities for `LEANBACK_LAUNCHER` (and fall back to `LAUNCHER`) once at startup, hold the result in memory, and update it from a `PACKAGE_ADDED / REMOVED / CHANGED` receiver. Visibility uses a manifest `<queries>` intent filter, not `QUERY_ALL_PACKAGES` (restricted permission). Icons/banners are decoded off the main thread into a small `LruCache`; no image-loading library.
*Alternative:* Coil/Glide. Rejected: app artwork is all local drawables.

### D4. Layout and settings persistence in one small JSON file
Hidden / pinned / order, plus settings (motion level, ambient mood, quick-set look), are stored as one versioned JSON document in app-private storage (`org.json`, atomic write via temp file + rename), with `layout` and `settings` as separate sections so each can be reverted alone. Layout is keyed by package name; entries for removed apps are pruned on uninstall. A read failure falls back to defaults.
*Alternatives:* Room (DB, rejected by constraints), DataStore (extra dependency for one small document), `SharedPreferences` (acceptable, but ordered lists are awkward). JSON is simplest and fully inspectable.

### D5. First run shows every launchable app
Curation is "hide what you do not want", not "add what you do". Easier first impression and no empty screen; the long-press editor is the curation tool. (Assumption; see Open Questions.)

### D6. HDMI rail: state from `TvInputManager`, view with `TvView`
- Enumerate inputs of `TYPE_HDMI` from `getTvInputList()`.
- **Active** = input state is connected (`INPUT_STATE_CONNECTED`); **inactive** = disconnected. Standby-connected is treated as active. Updated live from a registered `TvInputCallback`.
- **Selected** is a separate visual marker for the input being viewed.
- Viewing: `TvView.tune(inputId, TvContract.buildChannelUriForPassthroughInput(inputId))`. Passthrough inputs are the supported path for unprivileged apps.
- Labels come from the system (`loadCustomLabel` first, then default label).
- Rail is persistent on the left in a compact form and expands on focus (Stage Manager-like in spirit; own glyphs and motion, no live thumbnails).
*Risk:* HDMI state quality depends on the TV's CEC/HPD reporting (see Risks).

### D7. Live TV in tiers; spike first
Tier A (preferred): enumerate the `TYPE_TUNER` input and tune channels directly in a `TvView`, with last-channel memory and channel up/down.
Tier B (fallback, always available): hand off to the system's live TV experience via intent and return to Hearth on Back.
Which tier works on this Google TV depends on whether the TV provider lets an unprivileged app read the tuner's channel list. The **first live-TV task is a spike** on the real device that decides A or B; the specs hold in both tiers (the "hand-off" requirement covers Tier B). No privileged permission (`ACCESS_ALL_EPG_DATA`, `TV_INPUT_HARDWARE`) is requested in either tier.
*Alternative:* write a custom TV input service for a network tuner. Rejected for v1 (scope).

### D8. Rendering: AGSL ambient glow, transform-only animation
The cool-surface / inner-warmth background is one AGSL `RuntimeShader` driven by time and an accent color, drawn at reduced resolution and scaled up. Tile and screen animation uses transform/alpha only (`graphicsLayer`), not layout, to keep frames cheap on a modest Google TV SoC. A single `HearthMotion` object holds durations and easings so the feel is tuned in one place, and it reads the system animator scale for the reduced-motion requirement.
Accent color per tile is computed from a downscaled sample of its icon/banner (no Palette library) and cached.
*Alternative:* pre-rendered video/animated backgrounds. Rejected: size and flexibility.

### D12. Settings screen: one more `Screen` state, built from the same components
Settings is a `Screen.Settings` state reached from a top-right `HearthTile`-style button on Home (D1), so no new Activity or navigation library. Rows use the shared components (toggle row, choice row, action row, `HearthOverlay` for confirmations). Motion level and ambient mood live in a `Settings` value read by `HearthMotion` and `HearthBackground`, so changes apply live and to the DreamService with no extra wiring. Effective motion = min(user level, system animator scale).
**Quick-set looks** are a short fixed list of presets, each a (motion level, ambient mood) pair, for example Hearth (Full + spectrum drift), Calm (Reduced + a fixed warm accent), and Minimal (Off + a fixed neutral accent). The active look is derived by comparing current values with each preset; no match shows "Custom". Final names and accents are visual tuning.
**Default-launcher guidance:** detect with `RoleManager.isRoleHeld(ROLE_HOME)` (falling back to resolving the HOME intent and comparing the package). If not the home app, try the system home-app settings intent only when it resolves on the device; otherwise show the ADB / disable-stock-launcher steps confirmed in the hardware spike. Re-check on resume. The app never attempts a privileged role change itself.
*Alternatives:* a full preferences UI (`androidx.preference`, rejected: extra dependency and poor TV focus), auto-applying the home role (not possible unprivileged on Google TV).

### D9. DreamService reuses the same ambient drawing
`HearthDream : DreamService` hosts a `ComposeView` showing the shared `HearthBackground` plus a drifting clock. A `DreamService` is not a `ComponentActivity`, so it needs a small lifecycle / saved-state owner shim for Compose. If that proves flaky, fall back to a plain custom `View` drawing the same shader.
Any key finishes the dream (`isInteractive = false`; key events dismiss). No network access, so it also complies with `runtime-constraints`.

### D10. Dependencies: drop what we do not need
- Remove `appcompat`; change `Theme.Hearth` parent to a framework no-action-bar theme.
- Keep Compose BOM, activity-compose, core-ktx, lifecycle-runtime-ktx.
- `tv-material` (alpha) is only needed if we use its components; Hearth builds its own components, so the plan is to drop `tv-material` and use `androidx.compose.foundation` lazy lists with focus restoration. `tv-foundation` is kept only if a task proves pivot-scrolling needs it.
- Enable R8 (`isMinifyEnabled` / resource shrinking) and add a baseline profile.

### D11. Remote handling at the Activity edge
All raw key events (`KEYCODE_TV_INPUT`, `KEYCODE_TV`, `KEYCODE_GUIDE`, `KEYCODE_MENU`, `KEYCODE_CHANNEL_UP/DOWN`, `KEYCODE_BACK`) go through one `RemoteKeys` mapper that turns them into actions for the current `Screen`. D-pad and Select use normal Compose focus. Long-press of Select is detected with the key-repeat/long-press path so it works the same on every tile.

## Risks / Trade-offs

- **[OTA channel access is unverified on Google TV]** Unprivileged apps may not read the tuner's channels → Tier B hand-off is a first-class requirement, and a hardware spike is the first live-TV task. OTA also needs a tuner: a built-in TV tuner or a network tuner with its own TV input app. A Chromecast-with-Google-TV style streamer has no tuner.
- **[Becoming the default home on Google TV]** Google TV has no normal "choose default launcher" UI and may keep restoring its own → setup uses ADB (set Hearth as the home role holder and/or disable the stock launcher for the user); documented as a one-time install step and verified on the device. Exact commands are to be confirmed on the hardware; there is risk the stock launcher or setup flow resists replacement.
- **[HDMI state reporting varies by TV]** Some TVs report "connected" for unplugged ports or never report standby sources → active/inactive reflects what the system reports; selection is always allowed and shows "no signal" if empty.
- **[Heavy animation on a modest SoC]** "Tons of animation" can drop frames → transform-only animation, reduced-res shader, a frame-time check on the real device, and a `HearthMotion` level switch if needed. The budgets in `runtime-constraints` are the test.
- **[Default-launcher guidance may not work on Google TV]** The role-request / system home-settings screens may be missing or ignored on Google TV → settings falls back to showing steps, and the exact steps and detection reliability are verified in the hardware spike.
- **[Alpha TV libraries]** `tv-material` / `tv-foundation` are alpha (API churn) → depend on them as little as possible (D10).
- **[Live TV: "no channels" vs "access denied"]** An unprivileged app cannot tell a tuner with no scan from one whose channels it is not allowed to read. Hearth therefore hands off to the system live TV app whenever one exists and shows the "no channels" message only when none does; this narrows the live-tv spec's "tuner with no channel scan" message.
- **[Emulator finding: role is not enough]** On the Android TV emulator, holding the home role (`cmd role add-role-holder`) was not enough: Home still opened the stock launcher (`com.google.android.tvlauncher`) until it was disabled with `pm disable-user`. The stock package name differs by image; on Google TV it is expected to be `com.google.android.apps.tv.launcherx`. After disabling it, Settings showed "Hearth is the default".
- **[Compose inside a DreamService]** Lifecycle owners must be supplied manually → small shim; View fallback (D9).
- **[Sideload-only]** Play Protect may warn on install → acceptable for a personal device.
- **[Proposed budgets are guesses]** 1.5 s cold start, 500 ms warm, 15 MB APK are targets to confirm against the real device, not measured facts.

## Migration Plan

1. Build and run on the Google TV emulator (Android TV / Google TV image) for UI, focus, edit mode, and DreamService.
2. Install on the real Google TV for HDMI states, the OTA spike, performance numbers, and the "set as home" procedure.
3. Rollback: re-enable the stock launcher (`pm enable` the stock launcher package) and uninstall Hearth; no data outside the app is touched.

## Open Questions

- Exact palette hex values, motion curves, and Hearth logo / banner art (visual tuning, no spec impact).
- Whether pinned apps get their own labeled row or a marker in the main row (UI detail; spec says pinned come first).
- Whether to later add a "Live" row of favorite channels once Tier A is confirmed (not needed for v1).
