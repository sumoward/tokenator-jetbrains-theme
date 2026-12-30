# Tokenator Theme for JetBrains / PyCharm

The Tokenator theme. Gunmetal `#0B0E13`, black leather `#15181D`, chrome
silver `#C7CDD6`, robot-eye red `#FF1E2D`, electric blue `#2EA6FF`.
Not Financial Times style — the Tokenator poster drives it.

All tokens. All the time.

## What you get

1. Dark UI theme (`Tokenator.theme.json`) based on Darcula.
2. Editor colour scheme (`Tokenator.xml`), Python-focused: red keywords,
   blue strings, chrome types, gold numbers/decorators.
3. Loading bar: red-to-blue track, token shells behind, and the Tokenator
   image travelling along the bar as it fills
   (`TokenatorProgressBarUI.kt`, installed only while this theme is active).
4. Tokenator background image and plugin icon from the poster artwork.

## Honest limits

1. The travelling-Tokenator bar is a Swing `ProgressBarUI` delegate. IDE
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
