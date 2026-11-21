# Hearth

A lightweight, local-only, ad-free launcher for Google TV.

- **No network.** The app declares no `INTERNET` permission. `./gradlew check` fails if the merged manifest asks for anything beyond Hearth's own internal permission.
- **Apps you choose.** Long-press Select (or press Menu) on a tile to pin, hide, or reorder. Settings has a hidden-apps restore and a reset.
- **HDMI rail** on the left edge: filled dot = a source is connected, hollow ring = nothing connected.
- **Live TV** (over the air) via the TV Input Framework, with a hand-off to the system live TV app when channel data isn't readable.
- **Ambient screensaver**: pick "Hearth Ambient" in the system screensaver settings.
- **Settings**: top-right gear. Pick a look (Hearth, Calm, Minimal), make Hearth the home screen, reset.

## Build and run

```bash
./gradlew :app:installDebug      # debug build on a connected device/emulator
./gradlew :app:test              # unit tests
./gradlew check                  # tests + permission check
./gradlew :app:assembleRelease   # minified release APK (unsigned)
```

Requires Android Studio's SDK and a Google TV or Android TV device/emulator (API 33+).

## Make Hearth the default launcher (Google TV)

Settings → Make Hearth my home screen asks the system to switch using Android's home-role prompt (works on the Android TV emulator; confirm on your Google TV). If your TV doesn't offer it, use these ADB steps. **They are candidates that have only been tried on the Android TV emulator, not yet on a real Google TV, so confirm them on your device and update this section.**

1. On the TV: Settings → System → About, tap *Build* seven times, then enable USB/network debugging.
2. On a computer: `adb connect <TV-IP-address>`
3. Try the role command first: `adb shell cmd role add-role-holder android.app.role.HOME com.ST.Hearth`
4. If Home still opens the stock launcher (it did on the emulator, where the package is `com.google.android.tvlauncher`), disable it: `adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx`
5. Press Home on the remote.

To undo: `adb shell cmd role remove-role-holder android.app.role.HOME com.ST.Hearth` and `adb shell pm enable com.google.android.apps.tv.launcherx`, then uninstall Hearth if you like.

## Known gaps (see `openspec/changes/build-hearth-launcher/tasks.md`)

Not yet verified on a real Google TV: HDMI input listing and states, OTA channel access (whether an unprivileged app can read the tuner's channels, or Hearth must hand off to the system live TV app), the screensaver start, startup/frame-time budgets, and the default-launcher procedure above.
