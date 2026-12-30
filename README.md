# Tokenator Theme for JetBrains / PyCharm

The Tokenator theme. Gunmetal `#0B0E13`, black leather `#15181D`, chrome
silver `#C7CDD6`, robot-eye red `#FF1E2D`, electric blue `#2EA6FF`.
Not Financial Times style — the Tokenator poster drives it.

All tokens. All the time.

## Screenshots

First image is a real PyCharm Community 2024.3.5 capture with the
Tokenator theme applied (30 Dec 2026). The rest are design mockups.
All artwork is shotgun-free.

![Real PyCharm capture: Tokenator theme, red keywords, blue strings](docs/screenshots/pycharm-real.png)

*Real PyCharm capture — Tokenator theme applied, Python syntax in robot-eye red / electric blue.*

![Editor mockup: dark gunmetal PyCharm window, red keywords, blue strings](docs/screenshots/editor-mockup.png)

*Editor mockup — Python syntax in chrome / robot-eye red / electric blue.*

![Loading bar mockup: poster strip revealed left to right, percentage overlaid](docs/screenshots/loading-bar-mockup.png)

*Loading bar mockup (concept 5, poster strip) — shotgun/TD-free Tokenator crop revealed left to right as it fills, percentage overlaid inside the bar, words contained.*

![Colour palette and syntax colours](docs/screenshots/palette-syntax.png)

*Palette — gunmetal, black leather, chrome silver, robot-eye red, electric blue.*

![Tokenator background artwork, shotgun-free crop](docs/screenshots/background-artwork.png)

*Background artwork — shotgun-free crop of the Tokenator poster.*

![Tokenator Air mockup: Air prompt, transcript, tool card, approval, thinking strip](docs/screenshots/tokenator-air-mockup.png)

*Tokenator Air mockup — design mockup, not a live capture. See [docs/TOKENATOR-AIR.md](docs/TOKENATOR-AIR.md).*

## What you get

1. Dark UI theme (`Tokenator.theme.json`) based on Darcula.
2. Editor colour scheme (`Tokenator.xml`), Python-focused: red keywords,
   blue strings, chrome types, gold numbers/decorators.
3. Loading bar (concept 5, poster strip): wide bar holding a
   shotgun/TD-free Tokenator crop, revealed left to right as it fills
   (wipe, robot-eye red edge, unrevealed remainder darkened), percentage
   overlaid inside the bar and slogan contained inside it
   (`TokenatorProgressBarUI.kt`, installed only while this theme is active).
4. Tokenator Air variant (`TokenatorAir.theme.json`) for JetBrains Air agent surfaces.
5. Tokenator background image and plugin icon from the poster artwork.

## Honest limits

1. The poster-strip bar is a Swing `ProgressBarUI` delegate. IDE
   progress surfaces painted by the platform itself will only pick up the
   theme `ProgressBar` colours, not the image.
2. Background image support varies by IDE version and where the platform
   chooses to paint it; it is not a splash-screen replacement.
3. Not yet verified in a running PyCharm; reviewers, please check.
4. Not published to JetBrains Marketplace.

## Build

Requires JDK 21.

```bash
./gradlew buildPlugin
```

Install the zip from `build/distributions/` via
Settings → Plugins → ⚙ → Install Plugin from Disk, then
Settings → Appearance & Behavior → Appearance → Theme: Tokenator.

## Licence

MIT. Tokenator artwork © Brian Ward.

Artwork note: all Tokenator imagery in this plugin is shotgun-free crops of the poster (Brian, 30 Dec 2026).
