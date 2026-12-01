# Gameplay HUD alignment and spacing

This visual update targets `main`, which now contains the heart artwork and
HUD gain effects used during playtesting. The change is limited to HUD layout.

- Align the visible heart pixels with the LIVES text and use an 18px artboard.
- Increase LEVEL to 16pt and align its visual center with the other labels.
- Place coins between lives and level, and diamonds between level and score.
- Align currency icons with the visible bounds of their numbers.
- Keep a 43px currency baseline and a 56px separator, with space on both sides
  of the currency row. Move the item strip and boss health display below it.
- Reserve the taller header in the existing playfield bounds, keeping ships
  and entering enemies out of the HUD. Scoring, life counts, balance values,
  movement speeds, and combat rules are unchanged.
- Retain score fire, gain popups, coin pulses, and timed-run progress text.

## Verification

With JDK 17+, run from the repository root:

```sh
mkdir -p bin/hud-check/classes
javac --release 17 -d bin/hud-check/classes $(find src tests -name '*.java')
java -Djava.awt.headless=true -cp bin/hud-check/classes:res HudLayoutPreviewTest
java -cp bin/hud-check/classes:res engine.Core
```

The raster checks use the actual game font and renderer with 1/3/5 lives and
different score/currency lengths. Inspect normal stages and boss stages,
active item indicators, score-boost fire, pause/resume, and level transitions.

The screenshot below is rendered offscreen using the real HUD drawing code.
Space/ESC cash-out hint spacing is a separate PR.

![Gameplay HUD layout cases](screenshots/gameplay-hud-layout.png)
