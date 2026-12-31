# Tokenator Theme for JetBrains / PyCharm

The Tokenator theme. Gunmetal `#0B0E13`, black leather `#15181D`, chrome
silver `#C7CDD6`, robot-eye red `#FF1E2D`, electric blue `#2EA6FF`.
Not Financial Times style — the Tokenator poster drives it.

All tokens. All the time.

## Screenshots

First image is a real PyCharm Community 2024.3.5 capture with the
Tokenator theme applied (30 Dec 2026). The loading-bar render comes from
the plugin's own code, run outside the IDE. The rest are design mockups.
All artwork is shotgun-free.

![Real PyCharm capture: Tokenator theme, red keywords, blue strings](docs/screenshots/pycharm-real.svg)

*Real PyCharm capture — Tokenator theme applied, Python syntax in robot-eye red / electric blue.*

![Editor mockup: dark gunmetal PyCharm window, red keywords, blue strings](docs/screenshots/editor-mockup.png)

*Editor mockup — Python syntax in chrome / robot-eye red / electric blue.*

![Loading bar mockup: poster strip revealed left to right, percentage overlaid](docs/screenshots/loading-bar-mockup.png)

*Loading bar mockup (concept 5, poster strip) — shotgun/TD-free Tokenator crop revealed left to right as it fills, percentage overlaid inside the bar, words contained.*

![Loading bar rendered by the plugin code at six sizes](docs/screenshots/loading-bar-real.png)

*Loading bar drawn by the plugin code (1.0.2, outside the IDE) at six sizes. The face stays clear of the words, the slogan is dropped when there is no room, and a 4px bar shows the gradient only.*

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
5. Plugin icon from the poster artwork. The poster image ships only as loading-bar artwork; there is no IDE background image.

## Honest limits

1. The poster-strip bar is a Swing `ProgressBarUI` delegate. IDE
   progress surfaces painted by the platform itself will only pick up the
   theme `ProgressBar` colours, not the image.
2. Thin platform bars forced to ~4px paint as a clean gradient with a
   red wipe edge; the poster face, slogan and percentage need a bar at
   least ~14px tall (preferred height is 18px).
3. Verified in PyCharm Community 2024.3.5 under Xvfb (theme applies,
   real capture above); not yet verified in PyCharm 2026.3 / Air.
4. Submitted to JetBrains Marketplace (1.0.0 under review 30 Dec 2026;
   1.0.1 fixes the loading-bar installation).

## Build

Requires JDK 21.

```bash
./gradlew buildPlugin
```

Install the zip from `build/distributions/` via
Settings → Plugins → ⚙ → Install Plugin from Disk, then
Settings → Appearance & Behavior → Appearance → Theme: Tokenator.

## Support

If this plugin is useful to you, you can support its development via
[GitHub Sponsors](https://github.com/sponsors/sumoward) or
[Buy Me a Coffee](https://www.buymeacoffee.com/sumoward).

## Licence

MIT. Tokenator artwork © Brian Ward.

Artwork note: all Tokenator imagery in this plugin is shotgun-free crops of the poster (Brian, 30 Dec 2026).
