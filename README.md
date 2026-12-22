# MechPhone MATRIX v3.0-matrix (versionCode 3)
Matrix developer keyboard. Package com.mechphone preserved. Six original rows preserved plus developer symbol row and collapsible terminal panel.
- No emojis in UI
- Macro Studio in launcher app: 9 configurable slots, persisted, restore defaults, sequential ;; actions, alternating text, COPY/PASTE toggle with COPY>/PASTE> indicator
- CLEAR fixed: sends Ctrl+L only, no literal clear text
- START ENGINE hardcoded macro removed; slot MACRO_START_ENGINE is now configurable DEV ~/ by default
- Terminal panel: output, stderr marked, exit code, history, RUN, CTRL+C interrupt, clear output, copy output, cwd display, collapse
- Termux: RUN_COMMAND detection/permission + localhost authenticated bridge in termux-bridge/bridge.py
- Safety: explicit RUN only, exact command shown, localhost only, token auth, no auto-run clipboard
Build via GitHub Actions workflow included, or Android Studio.
