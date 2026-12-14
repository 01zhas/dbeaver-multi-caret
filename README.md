<p align="center"><img src="docs/media/multi-caret-mark.svg" width="88" height="88" alt=""></p>

<h1 align="center">Multi-Caret</h1>

<p align="center"><strong>Edit many places at once in DBeaver text editors, and wrap or reshape SQL lines in one step.</strong></p>

<p align="center">
  <img alt="Status: not released yet" src="https://img.shields.io/badge/status-not%20released%20yet-orange?style=flat-square"> 
  <a href="#compatibility"><img alt="DBeaver CE 26.2" src="https://img.shields.io/badge/DBeaver%20CE-26.2-2E8B74?style=flat-square"></a> 
  <a href="#compatibility"><img alt="Java 21+" src="https://img.shields.io/badge/Java-21%2B-0969da?style=flat-square"></a> 
  <a href="LICENSE"><img alt="Apache-2.0" src="https://img.shields.io/badge/license-Apache--2.0-blue?style=flat-square"></a> 
  <a href="https://github.com/01zhas/dbeaver-multi-caret/stargazers"><img alt="GitHub stars" src="https://img.shields.io/github/stars/01zhas/dbeaver-multi-caret?style=flat-square"></a>
</p>

<p align="center">
  <a href="#install">Install</a> ·
  <a href="#what-it-does">What it does</a> ·
  <a href="#keyboard">Keyboard</a> ·
  <a href="#build-and-test">Build</a> ·
  <a href="CONTRIBUTING.md">Contributing</a>
</p>

Select a word, press **Ctrl+Shift+Alt+D** to add the next match, and type: every caret changes together. Select several lines and type `(` to wrap each line. It works in the SQL editor and other text editors, runs locally and never touches your data.

> [!NOTE]
> **Not released yet.** The plug-in installs and runs in DBeaver CE 26.2.4 (checked in a real DBeaver on Linux). macOS and Windows are not verified yet. Known problems are in the [issues](https://github.com/01zhas/dbeaver-multi-caret/issues).

<p align="center"><img src="docs/media/mc-next-occurrence.gif" alt="In the DBeaver SQL editor a double-click selects the word name, Ctrl+Shift+Alt+D adds the same word on the next line, and typing title changes both" width="840"></p>

## Install

There is no public update site yet. Two ways to try it:

- **Platypus bundle** (all plug-ins of the suite): install the portable ZIP from the [Platypus](https://github.com/01zhas/dbeaver-platypus) repository with **Help → Install New Software… → Add… → Archive**.
- **This plug-in only:** run `bash build.sh package` (see below), then add `build/` ZIP the same way.

Restart DBeaver after installing. To remove: **Help → Installation Information → Installed Software → Multi-Caret → Uninstall**.

## What it does

| You want to | Do this |
| --- | --- |
| Edit every occurrence of a word | Select it, **Ctrl+Shift+Alt+D** repeatedly (**S** skips one, **A** takes all) |
| Edit the same column in many lines | **Ctrl+Shift+Alt+↑ / ↓** adds a caret above or below |
| Append to many lines | Select the lines, **Ctrl+Shift+Alt+I** puts a caret at each line end |
| Wrap in `( )`, `[ ]`, `' '`, `" "` | Select text and type the opening character. Several selections: each is wrapped alone |
| Wrap each line, comma separated | Select several lines and type `(`: one pair per line, commas between, none after the last |
| Turn lines into `IN ('a', 'b')` | Select lines, **Ctrl+Shift+Alt+K**. Quotes are escaped, blanks and duplicates dropped |
| Number selections 1, 2, 3 | Menu **Multi-Caret → Number 1, 2, 3** |
| Back to one caret | **Esc** (keeps the last caret) |

One undo step reverts a whole multi-caret edit. Pasting as many lines as there are carets puts one line in each caret.

<p align="center"><img src="docs/media/mc-in-list.gif" alt="Three selected lines alpha, beta, gamma become IN ('alpha', 'beta', 'gamma') after Ctrl+Shift+Alt+K" width="840"></p>

<p align="center"><img src="docs/media/mc-toolbar-menu.png" alt="The Multi-Caret toolbar drop-down lists every command with its shortcut" width="560"></p>

## Keyboard

On macOS read **Ctrl** as **Cmd**. All shortcuts are `Ctrl/Cmd+Shift+Alt+letter`: no `Option+letter` (types a character on macOS) and no `Ctrl+Alt+letter` (AltGr on many Windows layouts). Change any of them in **Preferences → General → Keys → Multi-Caret**.

| Keys | Command |
| --- | --- |
| Ctrl+Shift+Alt+D | Select next match |
| Ctrl+Shift+Alt+S | Skip match, select next |
| Ctrl+Shift+Alt+A | Select all matches |
| Ctrl+Shift+Alt+↑ / ↓ | Caret above / below |
| Ctrl+Shift+Alt+I | Carets at line ends |
| Ctrl+Shift+Alt+K | Lines to `IN (...)` |

Every command is also in the editor context menu **Multi-Caret**, the editor toolbar drop-down and **Help → Plug-in Shortcuts Cheat Sheet**. The status bar shows the number of carets.

## Compatibility

| | Status |
| --- | --- |
| DBeaver CE 26.2.4, Linux | Tested: unit tests, real SWT test, p2 install, live DBeaver run |
| macOS, Windows | Built in CI, not driven by hand yet |
| Java | 21 (the one DBeaver ships) |

Works next to SQL Ghost Text, Data Profiler, JSON Tools and Workspace Tabs. No shortcut overlaps with them or with DBeaver's own.

## Privacy

No network access, no telemetry, nothing is written outside DBeaver's preferences. **Help → Report Multi-Caret Issue…** opens a box with plug-in, DBeaver and OS versions to copy; it contains no SQL, paths or connection names.

## Build and test

```bash
bash build.sh test        # unit tests (JUnit 4)
bash build.sh package     # p2 repository ZIP; needs DBEAVER_DIR or DBEAVER_PLUGIN_DIR
```

The editing logic (`TextEdits`, `CaretSet`) has no SWT dependency and is unit tested. `itest/SwtSmoke.java` runs the handlers on real SWT under Xvfb.

## The DBeaver plug-in suite

Six plug-ins by the same author. Each installs and updates on its own; [Platypus](https://github.com/01zhas/dbeaver-platypus) installs them together.

<p align="center"><img src="docs/media/suite.png" alt="Marks of the six plug-ins: SQL Ghost Text, Data Profiler, Workspace Tabs, Multi-Caret, JSON Tools, Platypus" width="900"></p>

| Plug-in | What it adds |
|---|---|
| **[SQL Ghost Text](https://github.com/01zhas/dbeaver-sql-autocomplete)** | Finishes the SQL statement you were about to write |
| **[Data Profiler](https://github.com/01zhas/dbeaver-data-profiler)** | Profile columns and chart results |
| **[Workspace Tabs](https://github.com/01zhas/dbeaver-workspace-tabs)** | Folders, search and preview for open editors |
| **Multi-Caret** (this plug-in) | Many carets and one-step SQL wrapping |
| **[JSON Tools](https://github.com/01zhas/dbeaver-json-tools)** | JSON tree, search and copy path as SQL |
| **[Platypus](https://github.com/01zhas/dbeaver-platypus)** | One install for the whole suite |

## Documentation

[CHANGELOG](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · License: Apache-2.0.
