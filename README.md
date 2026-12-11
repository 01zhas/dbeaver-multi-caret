# Multi-Caret for DBeaver

Several carets and selections in DBeaver text editors, plus SQL-specific bulk edits.
Status: planning and core library. No DBeaver UI yet.

## Done (`TextEdits`, no SWT dependency)
- Wrap each selection or each line in `()`, `[]`, `''`, `""`.
- Carets at the end of selected lines.
- Lines to a list or `IN (...)` (quotes escaped, blanks and duplicates dropped).
- Numbering, case conversion (upper, lower, snake, camel).
- `CaretSet`: add/remove caret, next occurrence, skip, all occurrences, caret above/below, Esc keeps last, paste distribution (one line per caret).

## Next
1. Adapter: apply an edit as one undo step, set carets with `StyledText.setSelectionRanges`.
2. Commands and default key bindings (Eclipse multi-caret commands ship unbound).
3. Alt+click and Alt+drag; check interaction with SQL Ghost Text and DBeaver auto-wrap.

## Build and test
`bash build.sh` (needs JUnit 4).

License: Apache-2.0.
