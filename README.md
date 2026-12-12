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
`plugin/` (manifest, commands, default key bindings in the text editor scope: Alt+J next occurrence, Ctrl+Alt+Shift+J all, Alt+Shift+I carets at line ends, Ctrl+Alt+9 wrap in parentheses, ...), `src/dev/multicaret/ui` (handler on the focused `StyledText`), `feature/`. `bash build.sh package` builds the p2 ZIP. Verified: `itest/SwtSmoke.java` on real SWT under Xvfb, install via p2 director and start of DBeaver 26.2.4 with a clean log.

## Editor adapter (`plugin/`, `src/dev/multicaret/ui/CaretHandler.java`)
One handler class, one command per action (see `plugin/plugin.xml`). Default keys: Alt+J add next, Alt+K skip, Ctrl+Alt+Shift+J all, Alt+Shift+J remove last, Alt+Shift+Esc keep last, Ctrl+Alt+Up/Down caret above/below, Alt+Shift+G carets at line ends, Ctrl+Alt+9 wrap in `()`, Ctrl+Alt+' wrap in `''`, Ctrl+Alt+I lines to `IN (...)`. Edits are one undo step. Keys are suggestions: they can clash on macOS and Linux and are meant to be rebound in Preferences > Keys.

## Next
1. Verify in a running DBeaver under Xvfb (typing at several carets, undo, folding, SQL Ghost Text co-install).
2. Alt+click and Alt+drag; paste distribution (`CaretSet.distribute` is ready).
3. p2 package and release channels, like SQL Ghost Text.

## Build and test
`bash build.sh` runs the unit tests (JUnit 4). `DBEAVER_DIR=<unpacked DBeaver> bash build.sh compile` compiles the adapter.

License: Apache-2.0.
