# Tasks

## 1. Model

- [x] 1.1 `FocusPolicy` LIVE section (Right from row end, Left back, Up/Down within); verify with `FocusPolicyTest`
- [x] 1.2 `LiveRules` (recents first, then channel number; remember with cap); verify with `LiveRulesTest`

## 2. UI

- [x] 2.1 `SideColumn` haze cards angled at rest and flat when focused, no panel, 20 dp from the edge; verify with emulator screenshots
- [x] 2.2 `LiveSource` + right column (tuner, guide, channels, recents) with debug stand-ins; verify on the emulator, including that opening a channel moves it to the top
- [x] 2.3 Symmetric padding and the background centred on the screen; verify with an emulator screenshot (logo centred, equal margins)

## 3. Wrap-up

- [x] 3.1 Run `./gradlew check`, release-build memory and jank, and the earlier regression scenarios; update the README and `docs/bravia-trial.md` (Live TV column checks)
