# Changelog

## 1.0.2 — not released
- Loading bar: the face is placed between the slogan and the percentage. In 1.0.1 the slogan ran across it at most sizes. The slogan is dropped when both do not fit. The face's edges fade into the bar.
- The bar also installs on the Welcome screen. The previous bar returns before the plugin is disabled, updated or removed.
- `gradlew` is now executable. The 1.0.1 entry said so, but the file mode had not changed.
- Added tests for the loading bar and a GitHub Actions build with the JetBrains plugin verifier.
- The Air mockup no longer says the IJAI-6169 prompt contrast is fixed; that has not been checked in Air.

## 1.0.1 — 2026-12-30
Claude comprehensive-review fixes: static createUI so the poster loading bar actually installs (it never appeared in 1.0.0), face-crop panel anchored left-of-centre with full-width gradient track (no right-hand gap, no beard-only crop), preferred height 18px with clean 4px fallback, hierarchy listener removed on uninstall, scaled-poster cache map, dead editor colour keys replaced (DEFAULT_LINE_COMMENT/DEFAULT_BLOCK_COMMENT, PY.LINE_COMMENT, PY.STRING.U/B, DEFAULT_METADATA; PY.CLASS_REFERENCE/PY.CONSTANT removed), gradlew executable, real PyCharm screenshot committed.

## Unreleased

- Antigravity comprehensive-review fixes: SearchMatch WCAG contrast (blueDim), Air card/gold tokens wired into UI, DIFF_* editor attributes, EDT-safe startup with existing-bar refresh, timer only while indeterminate+showing, rounded clip, stale change notes, duplicate Button.default removed.

## 1.0.0 — 2026-12-30
First build: Tokenator dark theme, Python editor scheme, poster-strip loading bar (concept 5: Tokenator crop wipe-revealed left to right, percentage overlaid, words contained; shotgun/TD-free artwork), background image, plugin icon. Awaiting other-AI review; not on Marketplace.

Antigravity review fixes (30 Dec 2026): clean shotgun/TD/sliced-text-free artwork recrop, pluginIcon.svg, visible TODO, error wavy underline, contrast raises, top-level background schema, indeterminate paint no longer mutates bar value, listener restores previous ProgressBarUI.
- Claude re-check fixes: progress UI installs on startup when Tokenator already selected (post-startup activity + current-LaF check); indeterminate 50ms repaint timer verified stopped on uninstall; poster/sprite streams closed, cover-scaled poster cached, font from ProgressBar.font UI default, delegate colours read ProgressBar.* keys; light/dark plugin icons differ; docs screenshots excluded from jar; vendor email removed. ui["*"] verified as documented JetBrains wildcard, kept.
