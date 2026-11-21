# Proposal

## Why

Stock Google TV home screens are ad-driven, slow, and bury HDMI inputs and live TV behind recommendation rows. Hearth is a lightweight, local-only, ad-free launcher for a Google TV that puts the apps we choose, our HDMI inputs, and OTA live channels (local sports) first, with a polished, animated identity of its own. The repo currently holds only the Android Studio "Hello World" TV scaffold, so this change builds the product from the ground up.

## What Changes

- Replace the scaffold `MainActivity` Greeting with the Hearth home screen; register Hearth as a HOME + LEANBACK_LAUNCHER activity (`singleTask`).
- Add a curated apps home: rows of apps we decide to show, with long-press edit mode (hide / pin / reorder), persisted locally.
- Add a left-side HDMI input rail, in the style of a window-switcher rail (not a copy of any Apple asset), where each input has an active and an inactive state, built on `TvInputManager` + `TvView` passthrough.
- Add OTA live channels via the TV Input Framework, scoped to what an unprivileged app can do on Google TV (see design.md risks).
- Add native-remote handling: D-pad, Back, Menu, Input (`KEYCODE_TV_INPUT`), Live TV (`KEYCODE_TV`), Guide, channel up/down.
- Add a small settings screen opened from a button at the top-right of the home screen: show/hide apps, motion level (Full / Reduced / Off), ambient color mood, one-step quick-set looks, guided "make Hearth my default launcher" help, and revert-to-default for settings and for layout. Local only.
- Add a Hearth design system: "cool surface, inner warmth" palette radiating across the spectrum, ambient color fills, heavy animation, and a small set of universal components reused everywhere.
- Add ambient mode as a `DreamService` (system screensaver): clock, ambient color fills, generative visuals, no network.
- Enforce local-only operation: **no `INTERNET` permission**, so the no-ad-ware promise is verifiable from the manifest.
- Performance work: enable R8, add a baseline profile, drop `appcompat` (and move the activity theme off `Theme.AppCompat`), keep the app list in memory and refresh it on package-change broadcasts, no DB / DI / image-loading library.
- **BREAKING** (scaffold only): remove the placeholder purple Material theme, the `Greeting` composable, and the AppCompat theme parent.

## Capabilities

### New Capabilities
- `launcher-home`: HOME role, curated app rows, app launching, and long-press edit mode with locally persisted layout.
- `hdmi-input-rail`: left-side rail of HDMI inputs with active/inactive states and passthrough viewing.
- `live-tv`: OTA live channel viewing and channel switching via the TV Input Framework, with defined unprivileged-mode behavior.
- `settings`: top-right settings entry, app visibility, motion level, ambient mood, quick-set looks, default-launcher guidance, and revert to defaults.
- `remote-input`: mapping of the native Google TV remote keys to launcher actions and D-pad focus navigation.
- `design-system`: Hearth palette, motion, ambient color fills, and the shared UI components used by every screen.
- `ambient-dream`: DreamService screensaver with local-only visuals and clock.
- `runtime-constraints`: local-only (no `INTERNET`), no ads, and startup/size/dependency budgets.

### Modified Capabilities
<!-- None: openspec/specs is empty. -->

## Impact

- **Code**: `app/src/main/java/com/ST/Hearth/` (new package structure for home, inputs, live TV, ambient, design system), `MainActivity.kt`, `ui/theme/*`, `AndroidManifest.xml`, `res/values/themes.xml`, `app/build.gradle.kts` (R8 on, baseline profile, remove `appcompat`), `gradle/libs.versions.toml`, `keepRules/rules.keep`.
- **Platform**: Android 13+ (`minSdk 33`), Google TV. Uses `android.media.tv` APIs, `PackageManager`, `DreamService`.
- **Permissions**: no `INTERNET`; no privileged permissions (`ACCESS_ALL_EPG_DATA`, `TV_INPUT_HARDWARE`) are requested.
- **Device**: replacing the stock Google TV launcher needs an on-device step (ADB / disabling the stock launcher). The settings screen only guides the viewer through it; an unprivileged app cannot make itself the home app.
- **Settings**: stored in the same local JSON file as the app layout; adds a `settings/` package and a top-right settings button on the home screen.
- **Unknown until hardware test**: OTA tuner availability and channel access on the target Google TV.
