# Multi-Caret for DBeaver

Several carets and selections in DBeaver text editors, plus SQL-specific bulk edits.
Status: working plug-in (commands, key bindings, feature, p2 package). Not yet released.

## Done (`TextEdits`, no SWT dependency)
- Wrap each selection or each line in `()`, `[]`, `''`, `""`.
- Carets at the end of selected lines.
- Lines to a list or `IN (...)` (quotes escaped, blanks and duplicates dropped).
- Numbering, case conversion (upper, lower, snake, camel).
- `CaretSet`: add/remove caret, next occurrence, skip, all occurrences, caret above/below, Esc keeps last, paste distribution (one line per caret).

## Plug-in
`plugin/` (manifest, commands, default key bindings in the text editor scope: Ctrl/Cmd+Shift+Alt+D next occurrence, +S skip, +A all, +Up/Down caret above/below, +I carets at line ends, +K lines to IN; wrapping is done by typing ( [ { ' " ` over a selection. No Alt+letter or Ctrl+Alt+symbol, so macOS Option and Windows AltGr keep typing characters), `src/dev/multicaret/ui` (handler on the focused `StyledText`), `feature/`. `bash build.sh package` builds the p2 ZIP. Verified: `itest/SwtSmoke.java` on real SWT under Xvfb, install via p2 director and start of DBeaver 26.2.4 with a clean log.

## Next (UI polish)
1. Adapter: apply an edit as one undo step, set carets with `StyledText.setSelectionRanges`.
2. Commands and default key bindings (Eclipse multi-caret commands ship unbound).
3. Alt+click and Alt+drag; check interaction with SQL Ghost Text and DBeaver auto-wrap.

## Build and test
`bash build.sh` (needs JUnit 4).

License: Apache-2.0.

## Mouse access

No shortcuts needed: toolbar button **Multi-Caret** (drop-down with keys), editor context menu **Multi-Caret**, and **Plug-in Shortcuts Cheat Sheet** (context submenu / Help menu).

## Caret mode

Press Ctrl twice quickly: Up/Down then add carets (status line shows the mode), Esc finishes and keeps the last caret. With several carets Ctrl+Left/Right (Option+Left/Right on macOS) and the Shift versions move/select by word on every caret. Esc also reduces several carets to one outside the mode.
