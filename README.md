# Hearth

A buttery-simple, Apple TV-style home screen for Android TV, built for a Sony BRAVIA (Android TV 9, 32-bit,
2 GB RAM).

- **Just your apps.** A soft "top shelf" backdrop from the focused app, a top row of up to 5 favourites, and every
  other app below as banner tiles. A clock sits top-right. No rows from the internet, no recommendations, no ads.
- **Remote only.** Arrows move, Select opens. **Hold Select** (or press Menu) on a tile for Move, Add to / Remove
  from top row, and Hide. The **Hearth settings** tile at the end restores hidden apps, resets the layout, and opens
  the TV's own Settings.
- **No network, no permissions.** The APK requests nothing (not even `INTERNET`) and contains no native code.
  `./gradlew check` fails if that ever changes.
- **Light.** About 330 KB, plain Android Views. On the emulator: about 37 MB idle and a cold start in about 0.55 s.
- Left edge kept free for a future HDMI inputs rail.

## Build and test

```bash
./gradlew check                  # unit tests + lint (minSdk 28 API checks) + permission and native-code guards
./gradlew :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk (debug-signed, for sideloading)
```

Requires Android Studio's SDK and JDK 17+. `minSdk` 28, `targetSdk` 35.

## Emulator (AVD `TV_1080p`, Android TV, arm64)

Android TV API 28 images exist only for x86, which can't run on Apple Silicon. So the emulator runs a newer Android TV,
and lint guards the API level.

**The real TV may be connected to adb too: always pin the emulator** (`-s emulator-5554` or
`export ANDROID_SERIAL=emulator-5554`). Don't use `./gradlew installDebug`, because it installs on every connected
device.

```bash
adb -s emulator-5554 install -r app/build/outputs/apk/release/app-release.apk
tools/emulator-standins.sh --install       # stand-ins for the TV's apps (see below)
adb -s emulator-5554 shell pm disable-user --user 0 com.google.android.tvlauncher   # emulator only
```

The TV's streaming apps in `tv-backup-2026-11-21/apks/` are almost all 32-bit only and won't install on the arm64
emulator. Crackle installs as-is, and Tubi's backup is missing its splits. `tools/emulator-standins.sh` builds tiny
stand-in apps with the real package names, labels and banners. It reads the backup without changing it and writes to
`build/standins/`. Never install the stand-ins on the TV.

## Make Hearth the home screen on the BRAVIA

Facts for this TV, from its backup dumps and rehearsed on the emulator:

- The stock Home is **`com.google.android.tvlauncher`** (not `launcherx`, which is Google TV), and its HOME filter
  has **priority 2**. A sideloaded app can't outrank it. `cmd package set-home-activity` prints `Success` but Home
  doesn't change. Android 9 has no `cmd role`.
- What works: install Hearth, confirm it works, **then** disable the stock launcher with
  `pm disable-user --user 0 com.google.android.tvlauncher`.
- Sony keeps a safety net, `com.android.tv.settings/.system.FallbackHome`, which shows briefly after a reboot and
  takes over (as a blank screen) if no launcher is left.
- `com.google.android.leanbacklauncher` and `setupwraith` are also installed. Check that neither claims Home before
  disabling the stock launcher.

The full step-by-step, reversible procedure is in **[docs/bravia-trial.md](docs/bravia-trial.md)**. Each step waits
for a go-ahead. Short version:

```bash
TV=192.168.50.15:5555
adb -s $TV install app-release.apk
adb -s $TV shell pm disable-user --user 0 com.google.android.tvlauncher   # only after Hearth is confirmed working
```

**Undo:** `adb -s $TV shell pm enable com.google.android.tvlauncher` hands Home straight back. Uninstall Hearth only
after that; never while the stock launcher is disabled.

## Project notes

- Spec and design: `openspec/changes/rewrite-simple-home/`.
- The pre-rewrite Compose version (HDMI rail, Live TV, screensaver, themes) is in git history at commit `74f96d8`.
