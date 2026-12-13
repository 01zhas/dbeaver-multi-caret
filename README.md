# Multi-Caret for DBeaver

**Edit ten lines at once.** Several carets and selections in DBeaver's SQL editor, with the bulk edits SQL work needs: wrap, list, number, convert case. Familiar keys from VS Code and DataGrip, one undo step per edit.

> **Pre-release.** Checked in DBeaver CE 26.2.4 on Linux (real SWT under Xvfb, p2 install, clean log). Not yet released: install from a built ZIP, see below.

## What changes in your day

| You used to | Now |
|---|---|
| Retype a column name in six places | `Alt+J` adds the next occurrence of the word; edit all at once (`Ctrl+Alt+Shift+J` takes every occurrence) |
| Paste a column of ids and add quotes and commas by hand | Select the lines, `Ctrl+Alt+L`: `'a', 'b', 'c'`, quotes escaped, blanks and duplicates dropped |
| Put `(`…`)` around fragments one by one | Select them, `Ctrl+Alt+9`, or `[ ]` / `' '` / `" "` |
| Type at the end of many lines | `Alt+Shift+I` puts a caret at the end of every selected line |
| Paste N lines into N places | One line per caret |

Also: number selections `1, 2, 3`, upper / lower / snake_case / camelCase conversion, add a caret above or below, skip an occurrence, `Esc` keeps the last caret.

## Discoverable with the mouse

No need to learn keys first: a **Multi-Caret** toolbar button with a drop-down of every command, a **Multi-Caret** submenu in the editor context menu, and a *Plug-in Shortcuts Cheat Sheet* in the Help menu. Keys are ordinary Eclipse key bindings: rebind them in **Preferences → General → Keys**.

## Install

Until the first release is published, build the update site yourself:

```bash
export DBEAVER_DIR=/path/to/unpacked/dbeaver
bash build.sh package        # build/multi-caret-<version>.zip
```

In DBeaver: **Help → Install New Software… → Add… → Archive…**, pick the ZIP, select *Multi-Caret for DBeaver*, finish and restart.

Part of [Platypus](https://github.com/01zhas/dbeaver-platypus), which installs the whole suite at once and has an *Enabled* switch for this plug-in in **Preferences → Platypus**.

## How it is built

The edit logic (`TextEdits`, `CaretSet`) has no SWT or DBeaver dependency and is unit-tested. A thin handler applies it to the focused `StyledText`. The shipped `itest/SwtSmoke.java` exercises the real SWT widget. See [CONTRIBUTING.md](CONTRIBUTING.md).

Independent of, and installable alongside, [SQL Ghost Text](https://github.com/01zhas/dbeaver-sql-autocomplete), [Data Profiler](https://github.com/01zhas/dbeaver-data-profiler), [Workspace Tabs](https://github.com/01zhas/dbeaver-workspace-tabs) and [JSON Tools](https://github.com/01zhas/dbeaver-json-tools).

[Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · License: Apache-2.0.
