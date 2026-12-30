# Tokenator Air

Second theme variant in the same plugin, targeting JetBrains Air agent
surfaces: prompt, transcript, tool-call cards, diff view, approvals.

## Research finding (30 Dec 2026)

No public Air-specific theme keys are documented. JetBrains themes use
platform UI keys (`Object[.SubObject].[state][Part]Property`, see
https://plugins.jetbrains.com/docs/intellij/themes-metadata.html); Air
surfaces are expected to inherit TextArea/TextPane/EditorPane, Component
focus, Button.default, Diff, Notification, ToolWindow and ProgressBar
keys, but which keys actually reach Air prompt/transcript/cards needs a
runtime check in PyCharm with Air (UI Inspector, internal mode).
Known bug IJAI-6169: Air prompt black text on dark grey in dark mode —
this variant sets prompt foreground chrome on #0E1420 explicitly.

## Palette / WCAG

1. chrome #C7CDD6 on gunmetal #0B0E13 — 12.09:1
2. user blue #4DB8FF on prompt #0E1420 — 8.44:1
3. agent red #FF4D5E on card #171C24 — 5.27:1
4. gold #E8C547 on card — 10.19:1
5. white on Allow red #B3121F — 6.95:1
6. chrome on diff-add #123524 — 8.42:1; diff-del #3A1216 — 10.28:1

Blue = user/idle, red = agent/running/Allow, gold = tool/warning/approval border.

## Thinking indicator

Poster-strip indeterminate bar now repaints on a 50ms Swing Timer while
indeterminate and showing (stopped on uninstall) — fixes frozen idle bars.
