# Tasks

## 1. Behaviour

- [x] 1.1 Move mode takes one step per press and paces held keys at 350 ms; verify on the emulator that a short press and a `--longpress` both move one place

## 2. Visuals

- [x] 2.1 Focus emphasis (scale, shadow, ring, bold label) and slower eased timings (spring, labels, backdrop, cards, menu, scrolling); verify by walking the grid on the emulator and checking that janky frames stay below 5%
- [x] 2.2 Raised top row with a larger gap; full-bleed banner background (sharp logo in the band, dissolving into its own blur), drift and scroll; verify with emulator screenshots for a banner app and an icon-only app, and jank (<5%) and PSS (<60 MB) while flicking
- [x] 2.3 Full-height glass inputs sidebar with small cards and narrower content start; verify with emulator screenshots with stand-in inputs, and without inputs (release build)

- [x] 2.4 Settings as an overlay with Back control (dark fade, panel rise) and Apple TV-style app launch/return transitions without rebuilds on return; verify with emulator gfxinfo over repeated open/close and launch/return cycles
- [x] 2.5 Debug stand-in HDMI inputs mirror the BRAVIA's list and open a stand-in picture screen; verify on the emulator

## 3. Wrap-up

- [x] 3.1 Run `./gradlew check`, release build memory (PSS under 60 MB) and the earlier regression scenarios; update the README feature list
