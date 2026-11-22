# Hearth on the Sony BRAVIA: real-TV trial plan

**Status: step 2 done (2026-11-21, Hearth 2.0 installed; Home still the stock launcher). Step 1 skipped for
now (read-only, needed before step 5). Step 3 started: Hearth opened with `am start`, and the read-only results are
below. The remote checks are still to do. Home is still the stock launcher.**

### Step 3 results so far (2026-11-21, read-only from adb)

- Opened with no crash. The real banners render (Netflix, YouTube, Prime Video, Disney+, Hulu in the top row).
- First-ever cold start: `TotalTime` 1836 ms (over the 1 s budget; the first launch includes one-time work). Not
  re-measured, because someone was using the remote. Re-measure later with `am force-stop` + `am start -W`.
- Memory: 57.8 MB PSS right after start, settling to 24.6 MB (budget 60 MB).
- Inputs the TV reports (`HearthInputs` log): HDMI 1 (CEC device "UBP-X700", a Sony Blu-ray player), HDMI 2,
  HDMI 3/ARC, HDMI 4, plus composite "Video" (not shown: not HDMI). None have custom names, so to see "Switch", rename
  that port in Sony's input settings. **Sony reports every HDMI port as connected**, so all dots are lit. On this TV
  the dot doesn't mean much.
- Tuner present: `com.sony.dtv.tvinput.tuner/.AtscTunerInputService/HW0`, "Cable/Antenna" (for the Live TV check). Every step that touches the TV waits for an explicit
go-ahead in chat, one step at a time. Each step lists what it does, what to check, and how to undo it.

TV: Sony BRAVIA 4K GB ATV3, Android TV 9 (API 28), 32-bit ARM, `192.168.50.15:5555`.
APK: `app/build/outputs/apk/release/app-release.apk` (about 340 KB, no native code, minSdk 28, signed with the local
debug key). Its only permission is `READ_EPG_DATA`: read-only channel listing for the Live TV check, granted at
install with no prompt, local only.

## Ground rules

- **Pick a time when nobody is watching** (Dad plays Zelda on HDMI). Steps 1–4 are invisible or one keypress away
  from normal. Step 5 changes what Home does, and step 7 reboots the TV.
- **Always name the TV** with `-s 192.168.50.15:5555`. The emulator may be connected at the same time. Never use
  `./gradlew installDebug` while the TV is connected, because it installs on *every* connected device.
- **Stop at the first surprise**, undo that step, and report back. Don't improvise on the TV.
- Never uninstall Hearth while the stock launcher is disabled. With no launcher left, the TV shows Sony's blank
  `FallbackHome` (seen on the emulator). Always re-enable the stock launcher first.

```bash
TV=192.168.50.15:5555
adb connect $TV
```

## What the emulator rehearsal showed

On the `TV_1080p` emulator (Android TV 16), every step below was run in this order with the same commands:

- `set-home-activity` printed `Success` and changed nothing while `com.google.android.tvlauncher` was enabled (HOME
  priority 2, like the TV).
- Disabling it made Hearth Home at once, and that survived a reboot.
- `pm enable` handed Home straight back.

The TV runs a different Android version, so each step still needs checking there.

---

### Step 1: read-only look at Home handlers (needs go-ahead, read-only)

```bash
adb -s $TV shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME
adb -s $TV shell cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME
adb -s $TV shell df -h /data
```

Check:
- Which packages answer HOME, and at what `priority`. Expected: `com.google.android.tvlauncher` (2) and
  `com.android.tv.settings` `FallbackHome` (very low). **If `com.google.android.leanbacklauncher` or
  `com.google.android.tungsten.setupwraith` (`RecoveryActivity`) is also listed at priority ≥ 0, stop.** They could
  take Home instead of Hearth in step 5, and we decide together what to do before touching anything.
- There's at least 50 MB free on `/data`.

Undo: nothing to undo.

### Step 2: install Hearth (needs go-ahead)

```bash
adb -s $TV install app-release.apk
adb -s $TV shell pm list packages com.ST.Hearth
```

Check: `package:com.ST.Hearth` is listed. The TV looks the same; Hearth is just one more app in the stock
launcher's app list.

Undo: `adb -s $TV uninstall com.ST.Hearth`

### Step 3: try Hearth as an ordinary app (needs go-ahead)

```bash
adb -s $TV shell am start -W -n com.ST.Hearth/.MainActivity
```

Check with the remote:
- [ ] Tiles appear in under 1 s (`TotalTime` above), and the real apps show their banners. Netflix, YouTube and Prime
      Video should be in the top row.
- [ ] Arrows move focus smoothly. The focused tile lifts and shows its name, and the backdrop follows.
- [ ] **Hold an arrow down**: focus runs and stops within one tile of where you let go. The emulator couldn't
      test this.
- [ ] Select opens Netflix. Back returns to Hearth with Netflix still focused.
- [ ] Hold Select on a tile: the menu opens (Move / Add or Remove top row / Hide). Try Move, then put it back.
- [ ] **Inputs column**: there's one card per HDMI port the remote's Input list shows, with the same names
      (including any you renamed, e.g. "Switch") and a device name under it when HDMI-CEC reports one. The dot is
      filled for anything switched on.
      Also capture `adb -s $TV logcat -d -s HearthInputs:I` (what the TV reports for each input), in case a name or
      state looks wrong.
- [ ] Left from the first column → an input card; Select on the Switch's card shows the Switch full screen (Sony's
      player). Home brings Hearth back. Right returns to the tile you came from.
- [ ] **Live TV column** (right): shows Live TV with "Cable/Antenna" under it, and Guide. Select Live TV: Sony's TV
      app opens on the antenna and Home brings Hearth back. Select Guide: Sony's guide opens. Channel cards appear only
      if the TV lets Hearth read the channel list (same answer as the Live TV check below).
- [ ] Up from the top row → the gear next to the clock; Select opens Hearth settings → Open TV settings opens Sony's
      settings.
- [ ] Memory: `adb -s $TV shell dumpsys meminfo com.ST.Hearth | grep "TOTAL PSS"` is under 60 MB (60000 K).

Undo: press Home and the stock launcher is back. Nothing has changed yet.

### Step 4: ask nicely for Home (needs go-ahead)

```bash
adb -s $TV shell cmd package set-home-activity com.ST.Hearth/.MainActivity
```

Then press Home. Expected: the stock launcher still wins because of its priority 2, as on the emulator. If Hearth
opens, or a "choose a home app" dialog appears, that's fine; pick Hearth and skip step 5.

Undo: `adb -s $TV shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity`

### Step 5: disable the stock launcher (needs a separate, explicit go-ahead)

Only after steps 3–4 went well.

```bash
adb -s $TV shell pm disable-user --user 0 com.google.android.tvlauncher
adb -s $TV shell cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME
```

Check:
- [ ] `resolve-activity` names `com.ST.Hearth`.
- [ ] Home on the remote shows Hearth, from inside Netflix and from Sony's TV/HDMI screens.
- **If anything else answers Home** (Leanback launcher, a setup screen, a chooser, a blank screen), undo
  immediately and report.

Undo (Home goes straight back to the stock launcher):
`adb -s $TV shell pm enable com.google.android.tvlauncher`

### Step 6: remote buttons with Hearth as Home (needs go-ahead)

None of these depend on Hearth, but some TVs route them through the stock launcher. Check each and note any that
break:

- [ ] **Input** button → Sony's input list → HDMI (the Switch) shows, and Home comes back to Hearth. *This is the
      one that matters most for Dad.*
- [ ] **TV** / live TV button (Sony `tvx`), if used.
- [ ] **Netflix** button (and any other app buttons on the remote).
- [ ] **Mic / Google Assistant** button.
- [ ] **Settings** / Action Menu button. Hearth's settings page also has "Open TV settings" as a fallback.
- [ ] Volume, including holding it.

Undo: same as step 5 (`pm enable com.google.android.tvlauncher`).

### Step 7: reboot test (optional; needs its own go-ahead, nobody watching)

```bash
adb -s $TV reboot
# wait about 1–2 minutes, then:
adb connect $TV
adb -s $TV shell pm list packages -d | grep tvlauncher
adb -s $TV shell cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME
```

Check: after a few seconds of Sony's `FallbackHome`, Hearth appears. The stock launcher is still disabled.

Undo: same as step 5.

### Live TV check (separate; needs its own go-ahead)

This only reads. It answers "can Hearth see the antenna channels?", which decides how a later live-TV change (channel
row with recents) can work. It can run any time after step 2, and doesn't need Hearth to be Home.

1. Hearth → gear → **Live TV check**. Note what it shows: the tuner's name and how many channels are readable,
   with examples.
2. `adb -s $TV logcat -d -s HearthLiveTv:I` saves the same text.
3. Compare it with Sony's own channel list (TV button → channel list).

The result tells us which route is open:
- **Channels readable**: Hearth can show a channel row (recents first) and open channels in Sony's player.
- **0 readable while Sony shows channels**: the system hides them from Hearth. Live TV would stay a hand-off to
  Sony's TV app, and recents would only cover what Hearth itself opened.

Undo: nothing to undo.

---

## Going back, at any time

1. `adb -s $TV shell pm enable com.google.android.tvlauncher`. The stock Home is back immediately.
2. Optional, and only after step 1: `adb -s $TV uninstall com.ST.Hearth`

Without a computer, this is expected to work but hasn't been verified on this TV: Hearth settings → Open TV settings →
Apps → See all apps → Show system apps → **Android TV Home** → Enable.

The debloat changes from 2026-11-21 (`tv-backup-2026-11-21/`) are separate and are not touched by any step here.

## Things to watch after the trial

- Play Store updates to the stock launcher shouldn't re-enable it, but check `pm list packages -d` after a big
  system update.
- Hearth keeps no background service, so after a low-memory kill the first Home press is a cold start. It took
  about 0.55 s on the emulator; measure it on the TV in step 3.
