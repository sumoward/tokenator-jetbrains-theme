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

## Defaults: open panes, strongest model (Brian, 30 Dec 2026)

Brian wants Air to default to open panes, defaulting to the strongest
available model. Honest split of what controls what:

1. **Theme keys cannot do either.** A `.theme.json` only sets colours/
   borders. It cannot open tool windows/panes or pick a model.
2. **Model default is a user/agent setting, not plugin-controllable.**
   Per JetBrains Air docs, a session started from an agent reuses your
   last session's model/effort/mode for that agent; a session started
   from a preset uses the preset's saved model. No public plugin API
   lets a theme set another plugin's model choice, and doing so would
   spend the user's quota — a theme must not silently pick the priciest
   model. Exact user steps to get "strongest by default":
   1. Start a session with the agent, click the model name (or
      `Ctrl+Shift+M`), select the strongest model available on your
      account and highest effort — Air then reuses it for new sessions
      with that agent.
   2. Or save it as a preset (agent + model + instructions) and start
      sessions from that preset.
   3. For Junie, the Defaults presets run Lite/Normal/Hard/Frontier —
      Frontier is the strongest tier.
   Sources: https://www.jetbrains.com/help/air/air-in-ides-interact-with-the-agent.html
   and https://junie.jetbrains.com/docs/junie-in-air.html
3. **Open panes is IDE layout state, also user-owned.** Air sessions
   open in an editor tab by default, or the Agent Sessions tool window;
   Settings in Air's bottom-left, Show Chat → In Toolwindow switches to
   the right-hand tool window. A plugin *could* open tool windows
   programmatically on startup, but forcing panes open on every project
   open would fight the user's saved layout — not done here. If Brian
   wants it, it belongs behind an opt-in setting, default off.
