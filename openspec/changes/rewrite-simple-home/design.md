# Design

## Context

- Target: Sony BRAVIA 4K GB ATV3 (MediaTek), Android TV 9 / API 28, `armeabi-v7a` only, 2 GB RAM with about 450–760 MB free, 1920×1080 at 320 dpi (xhdpi, so 960×540 dp).
- Current Home is `com.google.android.tvlauncher/.MainActivity`, with a HOME filter at **priority 2**. Also present and enabled: `com.google.android.leanbacklauncher` (priv-app), `com.google.android.tungsten.setupwraith` (`RecoveryActivity`), and Sony's `com.android.tv.settings/…FallbackHome`. On another Sony set, cleanyourtv found that `setupwraith` also claims HOME and that `set-home-activity` "succeeds" but changes nothing while the stock launcher is enabled.
- The existing code is Compose with `minSdk 33` (snapshot `74f96d8`). It is replaced wholesale, as the proposal says.
- Reference: cleanyourtv `launcher/` (MIT, plain Java, `RecyclerView` + `dynamicanimation`, minSdk 26). We borrow patterns only, not code.
- Dev machine: Apple Silicon. Android TV API 28 images exist only for x86. The test device is AVD `TV_1080p` (API 36 TV, arm64, 2 GB, 1080p, 320 dpi).

## Goals / Non-Goals

**Goals:**
- One activity, one screen, one `RecyclerView`, and a tiny settings page. Kotlin, no Compose, no DI, no DB, no image library.
- Smooth 60 fps focus movement on a MediaTek TV SoC, and less than 1 s to show tiles.

**Non-Goals:**
- An inputs rail, Live TV, a screensaver, themes, widgets, a weather bar, search, voice, remote key remapping, catching the Home key, or system-setting writes.
- Taking over Home without ADB. An unprivileged app cannot make itself Home over a priority-2 system launcher.

## Decisions

1. **Plain Views + Kotlin, no Compose.** Compose adds about 3–5 MB of code and a slower cold start on 32-bit ART, where the JIT is weaker and there are no baseline-profile wins on API 28. Kotlin stays, because AGP 9 builds it in and R8 strips the stdlib to a few KB. *Alternative:* Java like cleanyourtv, rejected because the existing tests and toolchain are Kotlin and the runtime cost is nil after R8.

2. **A single `RecyclerView` with `GridLayoutManager` (5 spans) for the whole page.** The items are: shelf spacer (span 5), top-row tiles, a section gap (span 5), grid tiles, and the Settings tile. With one scrolling container, focus search and scroll-into-view come from the framework, and nested-RecyclerView focus bugs can't happen. The top row uses the same tile size as the grid (as on Apple TV): 5 columns in the 864 dp content width (960 dp minus 2×48 dp safe margin), each tile about 149 dp wide.
   - *Alternative:* a horizontal top-row RecyclerView nested in a vertical one, rejected because of focus-memory complexity and an extra layout pass.
   - *Alternative:* Leanback `BrowseSupportFragment`, rejected because it's heavy, looks "Google TV", and pulls in fragments.

3. **Custom focus rules on top of the framework.** A `FocusPolicy` (pure Kotlin, unit-tested) maps (current index, direction, section sizes) to the target index. It is applied in `LayoutManager.onInterceptFocusSearch`. That gives no wrapping, a reserved left edge, nearest-column Up/Down between sections, and Settings as the last stop. Key repeat: a D-pad event is dropped while a smooth scroll is still more than one item behind, the same idea as cleanyourtv's repeat throttling.

4. **Focus lift with `dynamicanimation` `SpringAnimation`** on `scaleX`/`scaleY` (stiffness about 1500, damping about 0.8, settling in about 150 ms), with `translationZ` for the shadow. The label is a `TextView` under the tile with an alpha fade. Moving mode uses a small looping rotation (±1.5°) on the moving tile only. *Alternative:* `ViewPropertyAnimator`, kept as a fallback, but a retargeted spring feels better under fast key repeat.

5. **Top shelf backdrop: a cheap blur.** The focused banner bitmap is drawn into a 48×27 bitmap and shown in a full-width `ImageView` with bilinear filtering and a dark gradient overlay. Upscaling a tiny bitmap gives a soft blur at no cost on API 28. `RenderEffect` blur only exists from API 31. Two stacked `ImageView`s cross-fade over 250 ms.

6. **App discovery.** `PackageManager.queryIntentActivities` for `LEANBACK_LAUNCHER` and `LAUNCHER`, merged by package, preferring the leanback activity and excluding our own package. `<queries>` in the manifest covers package visibility on API 30+ without `QUERY_ALL_PACKAGES`. Changes come from `LauncherApps.Callback`, which needs no receiver and no permission. A refresh also runs in `onResume` to catch anything missed while stopped.

7. **Banners.** `ActivityInfo.loadBanner()`, then `ApplicationInfo.loadBanner()`, then the icon on a colour sampled from it. They are decoded on one background thread, scaled to the tile's pixel size (about 320×180 px at xhdpi), and kept in an `LruCache` sized to 1/8 of `memoryClass`. `onTrimMemory(TRIM_MEMORY_UI_HIDDEN or higher)` evicts the cache. Labels render immediately, so tiles never wait on banners.

8. **Persistence in one `SharedPreferences` file.** Keys: `top` (ordered package list), `order` (ordered grid list), `hidden` (set). `HomeLayout` is a pure function: (installed apps, saved state) to (top row, grid). It is unit-tested and covers new, removed and hidden apps and the first-run default list (`com.netflix.ninja`, `com.google.android.youtube.tv`, `com.amazon.amazonvideo.livingroom`, `com.disney.disneyplus`, `com.spotify.tv.android`, …). The first-run (or just-reset) arrangement is saved as soon as it is shown, so later installs go to the end. Entries for missing apps are kept until the next edit, so an app that vanishes briefly during a Play update returns to its own place. `allowBackup="false"`.

9. **Manifest.** `MainActivity` uses `singleTask` and `stateNotNeeded`. One filter has `MAIN` + `HOME` + `DEFAULT`, and a separate filter has `MAIN` + `LEANBACK_LAUNCHER`. These are separate as in cleanyourtv, so a plain HOME query lists it once. The filter priority isn't settable for third-party apps; the system caps it at 0. `onNewIntent` with `CATEGORY_HOME` means Home was pressed while on top, so the screen resets to the top (remote-input spec). Back is consumed in `onKeyDown`; `targetSdk 35` keeps back delivered as a key event without predictive-back opt-in. `SettingsActivity` is a separate, non-exported, plain `ScrollView` of buttons.

10. **Build.** `minSdk 28`, `targetSdk 35`, `compileSdk 37`. Dependencies are only `androidx.recyclerview` and `androidx.dynamicanimation`, with JUnit for tests. R8 and `shrinkResources` are on in release, and release is signed with the debug key for sideloading, as in cleanyourtv. Kotlin metadata resources are excluded from the APK. The existing `VerifyManifestPermissions` task stays and gains a deny-list message. A new `verify<Variant>NoNativeLibs` check fails if the APK contains `lib/`.

## Risks / Trade-offs

- [The stock launcher keeps Home even after `set-home-activity`, as with priority 2 on another Sony set] → The trial plan disables `com.google.android.tvlauncher` only after Hearth has been launched manually and works, then confirms with `resolve-activity`. One command undoes it: `pm enable`.
- [With tvlauncher disabled, `leanbacklauncher` or `setupwraith`'s `RecoveryActivity` answers Home instead of Hearth] → Before changing anything, a read-only `cmd package query-activities` step for HOME lists every HOME handler. If one outranks Hearth, the plan stops and asks before touching it.
- [Remote's Input, Settings or app buttons stop working without the stock launcher, which cleanyourtv saw on Google TV sets where launcherx relays them] → On this ATV9 set Sony's own services (`tvx`, `sonysystemservice`) handle Input. The trial verifies Input → HDMI (for Dad's Switch), the Settings button and the Netflix button before anyone relies on it. The Settings tile in Hearth is a fallback for Settings.
- [After a reboot, Sony's `FallbackHome` shows for a few seconds or leaves a chooser] → The reboot test is a separate, optional, approved step at a time when nobody is watching.
- [No API 28 emulator on Apple Silicon] → `minSdk 28` lint (`NewApi`) fails the build on any API newer than 28 used without a guard. The emulator covers behaviour on API 36. The real TV is the only true API 28 test, and that is gated.
- [Backup APKs that are 32-bit only won't install on the arm64-only emulator] → Install what installs, list what didn't, and use stub apps with banners where needed to fill the grid.
- [Kotlin vs Java size] → R8 makes the difference negligible; the APK size is reported in the trial plan.

## Migration Plan

1. Implement on the emulator only (tasks 1–6).
2. Write `docs/bravia-trial.md`: numbered steps, each with its exact command, what to check, and its undo. Every step that writes to the TV says **needs go-ahead**. Order: read-only HOME handler query → `adb install` → manual `am start` launch test → `set-home-activity` → (only if needed and approved) `pm disable-user com.google.android.tvlauncher` → remote button checks → optional reboot test.
3. Rollback at any point: `pm enable com.google.android.tvlauncher`, `cmd package set-home-activity com.google.android.tvlauncher/.MainActivity`, `adb uninstall com.ST.Hearth`. The TV's other debloat state (`tv-backup-2026-11-21/`) is untouched by this change.

## Open Questions

- Exact default top-row order. It's easy to change later in one list, and the viewer can rearrange it anyway.
