# Tasks

## 1. Behaviour

- [ ] 1.1 Move mode takes one step per press and paces held keys at 350 ms; verify on the emulator that a short press and a `--longpress` both move one place

## 2. Visuals

- [ ] 2.1 Focus emphasis (scale, shadow, ring, bold label) and slower eased timings (spring, labels, backdrop, cards, menu, scrolling); verify by walking the grid on the emulator and checking that janky frames stay below 5%
- [ ] 2.2 Raised top row with a larger gap; hero logo in the shelf with a full-screen colour bleed; verify with emulator screenshots for a banner app and an icon-only app
- [ ] 2.3 Full-height glass inputs sidebar with small cards and narrower content start; verify with emulator screenshots with stand-in inputs, and without inputs (release build)

## 3. Wrap-up

- [ ] 3.1 Run `./gradlew check`, release build memory (PSS under 60 MB) and the earlier regression scenarios; update the README feature list
