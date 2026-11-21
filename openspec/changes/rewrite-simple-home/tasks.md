# Tasks

## 1. Clean slate and build setup

- [ ] 1.1 Delete the Compose sources, resources and tests (home, inputs, live, ambient, settings, ui, data, remote, controller) and the `build-hearth-launcher` change; verify `git status` shows only deletions under `app/src` and `openspec/changes/build-hearth-launcher`
- [ ] 1.2 Rework `app/build.gradle.kts` and `libs.versions.toml`: drop Compose and lifecycle, add `recyclerview` + `dynamicanimation`, `minSdk 28`, `targetSdk 35`, R8 + shrinkResources in release signed with the debug key, exclude Kotlin metadata; verify `./gradlew :app:assembleDebug` succeeds with a stub activity
- [ ] 1.3 Keep `VerifyManifestPermissions` (deny-list message naming the permission) and add `verify<Variant>NoNativeLibs`; verify `./gradlew check` passes, and fails when `INTERNET` is temporarily added to the manifest

## 2. Layout model (pure Kotlin)

- [ ] 2.1 Implement `AppEntry` and `HomeLayout` (installed apps + saved state → top row, grid; first-run defaults; top-row cap 5; hide/restore; move within section; drop missing apps) and verify with `HomeLayoutTest` covering every launcher-home and home-editing scenario that has no UI
- [ ] 2.2 Implement `LayoutStore` over `SharedPreferences` (`top`, `order`, `hidden`) with an injectable key-value interface; verify round-trip and reset in `LayoutStoreTest`
- [ ] 2.3 Implement `FocusPolicy` (no wrap, reserved left edge, nearest-column Up/Down between top row and grid, Settings last) and verify with `FocusPolicyTest` covering the remote-input scenarios

## 3. App discovery and launching

- [ ] 3.1 Implement `AppSource`: merge `LEANBACK_LAUNCHER` and `LAUNCHER` activities by package (prefer leanback, exclude Hearth), plus `<queries>` in the manifest; verify on the emulator that the installed apps appear once each
- [ ] 3.2 Hook `LauncherApps.Callback` and an `onResume` refresh; verify by installing and uninstalling an APK on the emulator while Hearth is shown
- [ ] 3.3 Launch with the leanback intent, falling back to the launcher intent, with a toast on failure; verify by launching a backup app and a disabled one on the emulator

## 4. Home screen UI

- [ ] 4.1 Build `MainActivity` (`singleTask`, separate HOME and LEANBACK_LAUNCHER filters), a single `RecyclerView` with 5-span `GridLayoutManager`, top-row and grid tile layouts, Settings tile, clock, and TV-safe margins; verify with a screenshot on `TV_1080p`
- [ ] 4.2 Banner loading: background decode at tile size, `LruCache` (memoryClass/8), icon-on-colour fallback, `onTrimMemory` eviction; verify that banner apps and an icon-only app render correctly, and that `dumpsys meminfo com.ST.Hearth` PSS is under 60 MB idle
- [ ] 4.3 Focus lift (spring scale + shadow + label fade) and top-shelf backdrop (tiny-bitmap blur, cross-fade); verify by D-pad walking on the emulator and checking `dumpsys gfxinfo` janky frames are below 5 percent
- [ ] 4.4 Wire `FocusPolicy` into focus search, add key-repeat throttling, handle Home via `onNewIntent` (scroll to top) and consume Back; verify each remote-input scenario with `adb shell input keyevent` on the emulator

## 5. Editing and settings

- [ ] 5.1 Hold-Select/Menu tile menu (Move, Add to/Remove from top row, Hide) with no menu on Settings; verify each option on the emulator, and that the layout persists across `am force-stop`
- [ ] 5.2 Move mode with wiggle, D-pad move within section, and Select/Back to finish; verify that the move-scenarios hold on the emulator
- [ ] 5.3 `SettingsActivity`: Hidden apps (restore), Reset layout (confirm), Open TV settings, version; verify each on the emulator

## 6. Emulator integration

- [ ] 6.1 Install the backup streaming APKs that support arm64 or have no native code on `TV_1080p` (the backup itself stays read-only), and record which were skipped as 32-bit only; verify with `pm list packages -3`
- [ ] 6.2 Make Hearth Home on the emulator (`cmd package set-home-activity`, and disable the stock launcher if needed, emulator only); verify that Home from inside an app returns to Hearth, and that it survives an emulator reboot
- [ ] 6.3 Run `./gradlew check` and `:app:assembleRelease`; verify that both pass, that the release APK has no `lib/`, and that `aapt2 dump badging` shows `minSdkVersion:'28'` and no `uses-permission`

## 7. Docs and real-TV plan

- [ ] 7.1 Rewrite `README.md` (what Hearth is, build/test commands, correct BRAVIA default-launcher procedure with `com.google.android.tvlauncher`, priority-2 note, FallbackHome, undo); verify the commands against what ran on the emulator
- [ ] 7.2 Write `docs/bravia-trial.md`: numbered, reversible steps, each marked **needs go-ahead** when it writes to the TV, with a check and an undo for each, and a "don't interrupt Dad" timing note; verify that every command in it ran on the emulator first, or is marked read-only

## Workflow follow-up

- Execute `docs/bravia-trial.md` on the real TV one step at a time, only with the user's go-ahead for each step.
- Archive this change after the TV trial confirms Hearth as Home.
- Later change: inputs rail on the left edge (HDMI 1–4).
