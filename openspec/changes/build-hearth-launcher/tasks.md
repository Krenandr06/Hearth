# Tasks

## 1. Project foundation

- [x] 1.1 Remove the `appcompat` dependency and change `Theme.Hearth` in `res/values/themes.xml` to a framework no-action-bar theme; verify `./gradlew :app:assembleDebug` succeeds and the app still launches on the emulator
- [x] 1.2 Enable R8 minify and resource shrinking in the release build type and add keep rules only as needed; verify `./gradlew :app:assembleRelease` succeeds and the release app launches
- [x] 1.3 Restructure packages (`home/`, `inputs/`, `live/`, `ambient/`, `settings/`, `remote/`, `ui/`), delete the `Greeting` scaffold and purple placeholder theme; verify the app builds and shows an empty Hearth screen
- [x] 1.4 Update the manifest: HOME + LEANBACK_LAUNCHER + DEFAULT filters, `singleTask`, `leanback` required, a `<queries>` entry for launcher activities, and no `INTERNET` permission; verify with `aapt dump permissions` (or the merged manifest view) that no internet permission is present
- [x] 1.5 Add a lint/CI-style Gradle check (or script) that fails if the merged release manifest contains `INTERNET` or any privileged/signature permission; verify it fails when `INTERNET` is temporarily added and passes when removed

## 2. Design system (`ui/`)

- [x] 2.1 Define the Hearth palette (cool dark base, warm inner glow, spectrum accents) and typography in `ui/theme`; verify a preview shows contrast of at least 4.5:1 for body text on the darkest and lightest ambient fills
- [x] 2.2 Implement `HearthMotion` (shared durations/easings, Full / Reduced / Off levels, effective level = lower of the chosen level and the system animator scale); verify unit tests confirm durations are 0 when the system scale is 0 or the level is Off, and shorter for Reduced than for Full
- [x] 2.3 Implement the AGSL ambient glow `HearthBackground` (reduced-resolution shader, accent color input, spectrum-drift vs fixed-accent mood, cross-fade on accent change, drift stops at Off); verify on the emulator that the glow animates, the accent cross-fades in 300 to 600 ms, and a fixed accent ignores focus changes
- [x] 2.4 Implement `HearthTile`, `HearthRow`, `HearthRailEntry`, and `HearthOverlay` with shared focus lift/glow, TV-safe margins, and no other-company assets; verify with a component preview that all four use the same focus style and changing it in one place updates all
- [x] 2.5 Implement accent-color extraction from a downscaled icon/banner sample with caching; verify a unit test returns a stable color for a known test bitmap

## 3. Remote input

- [x] 3.1 Implement the `RemoteKeys` mapper (Back, Menu, `KEYCODE_TV_INPUT`, `KEYCODE_TV`, `KEYCODE_GUIDE`, channel up/down, long-press Select) and the `Screen` state; verify unit tests map each key to the expected action per screen
- [x] 3.2 Implement Back behavior (close overlay/edit mode first, full-screen view returns home, no-op on resting home) and focus restoration on return; verify on the emulator by launching an app tile, returning Home, and confirming the same tile has focus

## 4. Home and app list

- [x] 4.1 Implement the app repository: query launcher activities, in-memory list, background icon/banner loading into an `LruCache`, and a package add/remove/change receiver; verify installing and uninstalling an APK on the emulator updates the list within 3 seconds
- [x] 4.2 Implement the versioned JSON store with separate `layout` (hidden, pinned, order) and `settings` (motion level, ambient mood, quick-set) sections, atomic write, pruning of removed apps, and independent per-section reset; verify unit tests for round-trip, corrupt-file fallback to defaults, pruning, and that resetting one section leaves the other unchanged
- [x] 4.3 Build the Home screen with `HearthBackground`, app rows from the repository and layout store (first run shows all launchable apps), and the top-right settings button (reachable with Up from the top row, always present even with no visible apps); verify on the emulator that first run lists the installed TV apps, hidden apps are absent, and the settings button gets focus with Up
- [x] 4.4 Implement app launch with failure handling (message, stay on Home, remove if uninstalled); verify launching a working app and an uninstalled app on the emulator
- [x] 4.5 Implement long-press edit mode (hide, pin, move with D-pad, Back to exit) and pinned-first ordering; verify on the emulator that a reorder and a pin survive an app restart and a device reboot

## 5. HDMI input rail

- [ ] 5.1 Implement the `TvInputManager` wrapper listing HDMI inputs with labels and live connected/disconnected state via `TvInputCallback`; verify unit tests with a fake wrapper and, on the emulator, that the list appears
- [ ] 5.2 Build the left rail UI (compact, expands on focus, active/inactive/selected states distinguishable by more than color, hidden when no HDMI inputs) and rail focus navigation (Left from leftmost tile, Input key); verify on the emulator that Left and Input move focus into the rail
- [ ] 5.3 Implement the full-screen input viewer with `TvView` passthrough tuning, the "no signal" overlay for inactive inputs, and Back to home; verify on the real Google TV with at least two inputs, one connected and one empty
- [ ] 5.4 Verify live state changes on the real device by plugging and unplugging a source and confirming the rail updates within 2 seconds; record any TV-specific reporting quirks in design.md

## 6. Live TV

- [ ] 6.1 Spike on the real Google TV: determine whether an unprivileged app can read the tuner's channel list and tune it in a `TvView`; record the result (Tier A or Tier B) in design.md and verify the note names the exact device and OS build
- [ ] 6.2 Implement the Live entry and Live TV key behavior with the no-tuner and no-channels messages; verify on the emulator (no tuner) that the message appears and Back returns home
- [ ] 6.3 Implement the chosen tier: Tier A (tune channels in a `TvView`, last-channel memory, channel up/down with a brief channel banner) or Tier B (hand off to the system live TV app and return on Back); verify on the real device that live OTA video plays and Back returns to Hearth
- [ ] 6.4 Wire the Guide key to the system live TV guide when live TV is available; verify on the real device that Guide opens the guide

## 7. Ambient dream

- [ ] 7.1 Implement `HearthDream` as a `DreamService` showing the shared ambient drawing (following the ambient mood and motion level settings) and a drifting clock, with the lifecycle owner shim for Compose and any-key dismissal; verify it appears in the system screensaver list and can be started with `adb shell am start -a android.settings.DREAM_SETTINGS`/the "start now" action on the emulator
- [ ] 7.2 Verify clock drift (position changes within 5 minutes), offline behavior (airplane/no network), and dismissal by a key press on the emulator

## 8. Settings

- [x] 8.1 Add `Screen.Settings` and the settings screen shell (open from the home button, Back returns with the button focused) using shared components (toggle row, choice row, action row, `HearthOverlay` confirmation); verify on the emulator that the screen opens and closes by remote only and focus returns to the button
- [x] 8.2 Implement Show/hide apps (toggle list synced with edit mode) and Revert layout with confirmation; verify on the emulator that hiding in settings hides on Home, hiding via edit mode shows off in settings, and revert restores the default layout *(Simplified: hiding is in edit mode; settings only restores hidden apps.)*
- [x] 8.3 Implement Motion level (Full / Reduced / Off) and Ambient mood (Spectrum drift or fixed accent from a short list) wired live into `HearthMotion` and `HearthBackground`, including the screensaver; verify on the emulator that changes apply immediately and a system animation scale of 0 overrides Full *(Simplified: motion and ambient are set through the three looks.)*
- [x] 8.4 Implement Quick-set looks (short list of motion + ambient presets, active-look or "Custom" indicator); verify unit tests for preset matching and, on the emulator, that applying a look changes both settings at once and a manual change shows "Custom"
- [x] 8.5 Implement Revert settings with confirmation (independent of layout) and persistence of settings across restart and reboot; verify unit tests that reverting settings leaves the layout unchanged and a corrupt settings section falls back to defaults *(Simplified: one Reset action for look and layout.)*
- [ ] 8.6 Implement Default-launcher guidance (home-role detection, system home-app settings intent only when it resolves, otherwise on-screen steps, re-check on resume); verify on the emulator and on the real Google TV that the status is correct before and after Hearth is made the home app, using the procedure recorded in the 6.1 / 9.3 hardware work *(Now uses the system home-role prompt; the prompt appears on the emulator, final switch unconfirmed there; confirm on the real TV.)*

## 9. Performance and release

- [ ] 9.1 Add a baseline profile (Macrobenchmark or the baseline profile Gradle plugin) covering cold start and home navigation; verify the release build includes the profile
- [ ] 9.2 Measure cold start, warm return, frame times during focus animation, and APK size on the real Google TV; verify against the budgets in `runtime-constraints` (1.5 s, 500 ms, no dropped frames in normal navigation, 15 MB) and tune motion/shader resolution if any budget is missed
- [ ] 9.3 Document the one-time install and "make Hearth the home app" procedure for Google TV (and rollback) in `README.md`, based on what actually works on the device, and keep the settings screen's on-screen steps identical to it; verify by following the README from a factory-default launcher state

## 10. Integration check

- [ ] 10.1 Run the full flow on the real Google TV with the remote only: boot, Home, launch an app, return, edit and reorder, open settings and apply a quick-set look and revert it, switch to an HDMI input and back, watch an OTA channel, let the screensaver start and dismiss it; verify every scenario in the specs passes or is recorded as a known gap
