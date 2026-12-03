# Helix config

My Helix setup on Termux, plus `td` (todos, reminders, the agenda) and `tl`
(time log), driven by the keys under `space ,`. How they work:
[docs/agenda.md](docs/agenda.md); every key: [docs/keys.md](docs/keys.md).

The tentative buffer-specific AI conversation bindings under `space .` are
documented in [docs/agent-sessions.md](docs/agent-sessions.md).

## What td / tl need

**Always**

- **My Helix fork** (`main-kuba`, built from `~/SRC/helix`), as `~/bin/hx`
  with its runtime next to it (see the symlink below). Stock Helix rejects
  `config.toml`: `space , a` / `A` / `g` / `G` call `fold_all` and `editor` sets `review-agent`, both of which only the fork has.
  The fork also does the agenda folding (`runtime/queries/td/folds.scm`) and
  the `-bold` in `themes/github_light.toml` that keeps dates in bold tasks
  plain.
- **bash**: `editor.shell` uses `env BASH_ENV=$HOME/bashrc bash -c` to load
  shared functions and environment settings from `~/bashrc` without login
  startup files. `~/.bashrc` sources the same file for terminal sessions. The
  prompt keys (`space , n`, `N`) read what you type from
  `$BASH_EXECUTION_STRING`.
- **Python 3**, standard library only, for `bin/td` and `bin/tl`. No config
  files: `$TL_DIR` (default `~/tasks`) and `$TD_FILE` (default
  `~/tasks/todo.md`) are the only settings that matter day to day.
- **harper-ls** (optional): the language server for task files. Without
  it, Helix only warns.

**Reminders (Termux on Android only)**

- Both the **Termux:API Android app** (from the same source as Termux)
  and the **`termux-api` shell package**: installing the app alone does
  not provide the notification command. Restoring home or dotfiles on a
  new system does not install the shell packages. Reminders use
  `termux-notification` and `termux-wake-unlock`. Tapping a notification
  opens the original task at its reminder line in `~/bin/hx` in a new
  Termux session.
- `pkg install ecj dx`: they build `bin/TdAlarm.java`, the exact-alarm
  helper.
- Allow notifications for Termux:API in Android's app settings, and set
  Termux and Termux:API to *Unrestricted* battery use.
- Run `~/.config/helix/bin/td install` on first setup, on a new or restored
  Termux installation, and whenever `bin/TdAlarm.java` changes.

From any directory:

```sh
pkg install python termux-api ecj dx
~/.config/helix/bin/td install
termux-notification --title "Helix reminder check" --content "Notifications work" --sound
```

### Schedule a reminder in Helix

1. On an open task in `~/tasks/todo.md` or a task file, press `space , s`.
2. Adjust the stamp to a **future** time, by editing it or using `+` / `-`
   on its date or time. A stamp left at "now" is recorded without notifying.
3. Save with `:w`. Helix's `td-save` language server runs a scheduler tick
   after the write and arms the next Android alarm.

A reboot or force-stop clears Android's alarms. Open the agenda or run
`~/.config/helix/bin/td tick` to re-arm them.

New notifications find the reminder's current line when tapped, so saved
lines added above it and advancing recurring dates do not leave a stale
jump. The lookup prefers the original line text, then its task text and
date, then the task text with the date ignored. Multiple matches use the
one nearest the original line; a missing match uses the original line,
clamped to the file's current length. It reads the saved file at its
original path. Already-posted notifications keep their old tap action.

### If reminders stop

First run the notification check above. A missing `termux-notification`
means the shell package needs installing; if the command runs but nothing
appears, check Termux:API's notification permission and channel settings.
Then check the scheduler:

```sh
~/.config/helix/bin/td tick
cat ~/.cache/td/last-tick
tail -n 5 ~/.cache/td/alarm.log
```

`last-tick` should show the current local minute. `alarm.log` records
failures to arm the alarm; old errors remain after a successful repair.
If a direct `td tick` works but opening the agenda does not advance
`last-tick`, run `~/.config/helix/bin/td list >/dev/null`, wait a few
seconds, and check `last-tick` again. This exercises the agenda's automatic
refresh and shows Python exit-callback errors that Helix can hide.

Android 14+ [requires the alarm JAR to be read-only](https://github.com/termux/termux-packages/issues/16255), otherwise
`app_process` can abort with `exit -6`. `td install` now builds a read-only
JAR, and a tick repairs writable helpers left by older versions.

Steps and checks: [Quick start](docs/agenda.md#quick-start).

## Highlighting task files

`languages.toml` makes `~/tasks/*.md` and the agenda (`~/.cache/td/agenda.md`)
a language of their own, `td` (markdown's grammar), so their colours don't
touch other markdown. Its queries are in `runtime/queries/td` and
`td.inline`, and add only td's rules on top of upstream's markdown ones.

`td.inline` builds on upstream's `markdown.inline` queries, but an
`; inherits:` line can't name a language with a dot in it. So
`runtime/queries/markdown_inline` is a symlink to them, a relative one:
`../../../../bin/runtime/queries/markdown.inline`, which is
`~/bin/runtime/queries/markdown.inline`. If the link is broken, task lines
keep td's own colours but lose markdown's inline ones (bold, italics, code,
links).

Open tasks are bold, and their dates (in backticks or brackets) are grey
`ui.text.inactive`. Helix lays the date's style over the task's, so the
date would be grey and bold. `themes/github_light.toml` is stock
`github_light` with one change, `-bold` on `ui.text.inactive`, which takes
that bold off (the `-` needs the fork). It applies only while `theme` is
`github_light`: under another theme the dates are bold again, unless that
theme gets the same override.

### Setting up the symlink

Git keeps the link itself. It only needs Helix's runtime at `~/bin/runtime`,
the place `~/bin/hx` looks for it anyway:

```sh
ln -s ~/SRC/helix/runtime ~/bin/runtime
```

Check it:

```sh
ls ~/.config/helix/runtime/queries/markdown_inline/   # highlights.scm  injections.scm
hx --health td                                        # Highlight queries: ✓
```

If Helix's runtime lives somewhere else, point the link at it instead,
keeping the link's name:

```sh
ln -sfn /path/to/helix/runtime/queries/markdown.inline \
  ~/.config/helix/runtime/queries/markdown_inline
```

That changes a tracked file, so don't commit it.

### Grammars

`languages.toml` limits Helix to five tree-sitter grammars with
`use-grammars = { only = ["markdown", "markdown_inline", "python", "cpp", "rust"] }`.
Fetch and build only those (needs `git` and a C/C++ compiler):

```sh
hx --grammar fetch   # clones the five grammar sources
hx --grammar build   # compiles them to ~/.config/helix/runtime/grammars/*.so
```

Run these with the fork's `hx`. Stock Helix can't parse `languages.toml`, so
it ignores `use-grammars` and fetches every grammar.

### Themes

`config.toml` uses `andromeda`, with the GitHub themes as alternatives. To
download them into `themes/` from upstream Helix:

```sh
cd ~/.config/helix/themes
for t in andromeda github_dark github_dark_dimmed github_dark_high_contrast \
         github_dark_colorblind github_dark_tritanopia github_light_colorblind \
         github_light_high_contrast github_light_tritanopia; do
  curl -fsSL -o "$t.toml" \
    "https://raw.githubusercontent.com/helix-editor/helix/master/runtime/themes/$t.toml"
done
```

`github_light` isn't in the list because `themes/github_light.toml` is the
override described above. It inherits stock `github_light` from the runtime.
If the runtime doesn't have that file, put the stock one in
`runtime/themes/`:

```sh
mkdir -p ~/.config/helix/runtime/themes
curl -fsSL -o ~/.config/helix/runtime/themes/github_light.toml \
  https://raw.githubusercontent.com/helix-editor/helix/master/runtime/themes/github_light.toml
```
