# agenda — `td` + `tl` design

Two companion scripts in this folder, both pure Python stdlib, both without
config files (env vars and defaults):

- `tl` — time log: clock in and out of task files, summaries
- `td` — todos: the inbox, task files, reminders, the agenda

Every key, and why each is built the way it is, is in [keys.md](keys.md).
This file is the design.

## Quick start

Tasks, the agenda and `tl` work anywhere. Reminders need Termux on Android.
The first time:

1. **Termux:API**: install the Termux:API app from the same place as
   Termux (F-Droid), and its commands: `pkg install termux-api`. Check that
   `termux-notification -c hello` shows a notification.
2. **Build tools** for the alarm helper: `pkg install ecj dx` (about 10 MB;
   both run on Android's own Java runtime, so no JDK).
3. **Battery**: in Android's settings, set Termux and Termux:API to
   *Unrestricted* (Apps → Termux → Battery). On Samsung, also add both to
   *Never sleeping apps* (Battery → Background usage limits) and turn off
   *Put unused apps to sleep*, which stops a sleeping app's alarms.
4. **Install**: `~/.config/helix/bin/td install`. It builds
   `bin/TdAlarm.java` into `~/.cache/td/td-alarm.jar`, writes the `td-tick`
   shim, and arms the next reminder. Re-run it whenever `bin/TdAlarm.java`
   changes.
5. **Try it.** Add `- [ ] test 2026-10-14 18:05` to todo.md, with a time a
   few minutes ahead, save with `:w` to arm the reminder, and lock the
   screen. The notification arrives at that minute. If
   it doesn't, `~/.cache/td/alarm.log` says why the alarm wasn't set, or run
   `td tick` in a shell to see it.

Off Termux, `td tick`, `install`, `uninstall` and `fire` refuse and say
so; `TD_TERMUX=1` forces them on (see [Environment](#environment)).

## Tasks

### The inbox

`$TD_FILE` (default `~/tasks/todo.md`) holds one bullet per task. The
character in the checkbox is the state:

| state | checkbox |
|-------|----------|
| todo | `[ ]` |
| today | `[Y]` |
| active | `[A]` |
| waiting | `[W]` |
| done | `[x]` |
| ignore | `[!]` |

```
- [ ] call jon
- [Y] pay rent 2026-11-01 Sun 09:00 ++1m
- [A] refactor td parser
- [W] reply from bank
- [x] took bins out
- [!] call mom
```

Lowercase `[y]`, `[a]` and `[w]` read the same; `td` writes the uppercase
form when it changes a line. todo.md is the source of truth: the agenda is
a view of it.

### Task files

A task can have its own notes file in `$TL_DIR` (default `~/tasks`),
created by `space , P`:

```
# [A] refactor td parser

2026-11-01 10:00

- [x] outline the parser rewrite
- [ ] benchmark old vs new
```

The heading carries the task's state, kept in step by the status keys (see
[keys.md](keys.md#status-keys-in-other-files)). There is no link in the
bullet: the file is named after the bullet's text, its *slug*: lowercase,
every run of other characters turned into one `-`. A stamp, its repeater,
and `#tag` tokens (including chained `#tag1#tag2`) are left out of the file
name, and brackets around a stamp go with it (`stretch [2026-10-16 Fri 09:50 ++1h]`
is the file `stretch.md` with the heading `stretch`), so a leftover `[ ]`
never becomes part of either. Stamps and repeaters are also left out of the
heading, while `#tag` tokens stay on the heading (`# [ ] pay rent #home`)
so promoted and standalone file tasks keep their tags.

- `Costco run!` → `costco-run.md`
- `costCo RUN` → `costco-run.md` (the same file)
- `pay rent 2026-11-01 Sun 09:00 ++1m #home` → `pay-rent.md` (heading `# [ ] pay rent #home`)

An existing file is reused, never overwritten or numbered; promoting adds any
new `#tag` from the bullet to its heading. Renaming a
bullet unlinks it from its file: the file then shows on the agenda as a
file task or an orphan (below), and `space , p` no longer finds it.

### Tags

Tasks can carry one or more `#tag` tokens anywhere in the bullet text or in
their dedicated file, including its first heading, notes and subtasks —
space-separated (`#home #coop`) or chained (`#tag1#tag2`). Tags anywhere in a
dedicated file apply to its parent task, including standalone file tasks.
Tag matching is case-insensitive (`#Home` and `#home` are one tag), and tags
are normalized to lowercase in listings. A tag must start with a letter and
follow whitespace (or the start of the text), so
issue numbers (`#123`), URL fragments (`example.com#sec`), and heading
markers (`# `) are ignored.

Because tags are left out of the task slug and `added` hash, adding, changing,
or removing `#tag` on a bullet keeps its link to `~/tasks/<slug>.md`, keeps
its `added` order, and never re-fires an existing reminder. When a bullet has
a dedicated file, tags from both the bullet and the entire file apply.

Renaming from the agenda keeps heading-only tags on the heading; renaming
inside the file keeps bullet-only tags on the bullet. Tags shown in the
rename prompt follow your edits, including removal. In the grouped tag view,
the hidden group tag is kept when renaming; use `space , p` to edit its source
if you want to remove it. Tags in the file's body stay there when renaming.
Editing only tags keeps the existing filename, so its reminder history keeps
matching.

Files promoted before tag support keep their existing filenames (for example,
`pay-rent-home.md` for `pay rent #home`). Once found from their headings, these
links are remembered in the cache so later tag edits keep the files linked.
Existing first-seen, modified, scheduled and fired records are
carried forward automatically to the tag-independent keys. Moving a task to
day.md keeps its tags on the resulting heading while removing completed
reminders' stamps and repeaters.

### File tasks

A long-lived or clearly defined task can live in its file alone, with no
todo.md bullet: give the file a status on its first line,
`# [W] renew passport`. `space , n` creates one from a name you type, with
`# [ ] name` on the first line, and `space , N` on its agenda row, or inside
the file, renames it (file and heading together). Every name, new or changed, goes through the same
check: whitespace tidied, and a letter or digit needed for the file name. The agenda
lists it under that status (`[x]`/`[!]` hide it), marked ` (*)` like a
bullet with its own file, and `space , p` opens it. A file with a todo.md bullet follows the bullet
instead. A file with neither is an orphan.

### Time-log entries and reminders

`tl` and `td` both read lines that start with a date and a time. The dash
decides whose a line is:

```
2026-10-13 09:30 - 10:45 = 1h 15min  note     a time-log entry (tl)
- [ ] 2026-10-13 13:00 -                      a running time-log entry (tl)
2026-11-01 10:00                              a reminder (td)
- [ ] call bank 2026-10-12 10:00 - bring docs a reminder (td): the dash is not right after the start
```

A line that starts with date, time and a dash (after an optional `- `, `* `
or a checkbox in any state, `- [ ] `, `- [Y] `, ...) is a time-log entry:
`td` never fires its leading time, and `tl` logs it, or flags it under
"Check by hand" if it is malformed. Any
other date and time is `td`'s. Both scripts use the same pattern (`tl`'s
`ATTEMPT`, `td`'s `TL_ENTRY`), and `td test` checks they still match.
The reminder scanner skips Markdown code fences. `tl` still counts the
time entries inside fenced sections in `day.md`.

`tl` reads time entries in `todo.md` while ignoring todo bullets (`- [S] `), and `td` applies the dash rule there too: a
bullet that starts `- [ ] 2026-10-12 09:00 - …` is neither a time entry nor a reminder. Put the stamp
after the text.

## Reminders

### What fires

Any `YYYY-MM-DD HH:MM` (a weekday between them, `2026-11-01 Sun 10:00`, is
allowed and ignored) fires a Termux notification:

- in todo.md, on a bullet that is open: `[ ]`, `[Y]`, `[A]` or `[W]`
- in `~/tasks/*.md`, on any line, while the file's todo.md bullet is open,
  but on a subtask that is done or ignored (`- [x] book taxi 2026-10-20 10:00`).
  A bullet marked done by hand, or with `space . x`, stops its file too,
  whatever the heading says. A file with no bullet fires unless its first
  heading is `# [x]`, `# [X]` or `# [!]`.

Except the leading time of a time-log entry (above).

### When it fires

At the stamped minute, minus the lead time `TD_LEAD_MIN` (default 0). An
exact Android alarm wakes `td tick` then (see below), and the notification
arrives within about a second, with the screen off too.

A time fires once it is due if a tick saw it in the future (it is then in
`~/.cache/td/scheduled`), **or** if it was still to come at the previous
tick, that is, it was added since then (the previous tick's time is in
`~/.cache/td/last-tick`). So:

- A reminder added a few minutes before it is due fires on the next tick.
- Old dates in notes never fire: they were already past at the previous
  tick. On the very first tick nothing past fires.
- A `space , s` stamp of "now" never fires: `td stamp` records the times it
  writes that are already due, with their file (`~/.cache/td/stamped-now`), and
  the tick skips them. Edit the stamp to a later time and it fires as usual; so
  does another file's reminder for the same minute.
- The price: a time typed by hand after it passed, but after the previous
  tick (a note like "called 10:05" written at 10:10), fires once.
- A reboot clears the alarm. The next tick (opening the agenda is enough)
  fires what came due meanwhile, late, and arms the alarm again.
- A stamp with a `++`/`.+` repeater fires again every N units while its
  task is open (see [Recurring tasks](#recurring-tasks)).

Each reminder (its file, time and line text) fires once
(`~/.cache/td/fired`). Editing the time makes it a new reminder. Two
reminders at the same minute both fire, even in one file. A state change
(`[ ]` → `[Y]`) or `#tag` edit keeps the reminder's key, so a reminder that has
fired doesn't fire again; a repeater bump moves the stamp to the next cycle, which fires when due. A notification that fails isn't counted as
fired: it is retried a minute later. A reminder that fired stays on the
agenda, under RESCHEDULE, until you move its date or finish the task,
unless its line has a `++`/`.+` repeater: that one reminds you again at
its next time instead.

### How it runs

```
  td list, td edits                Android alarm (exact, owned by Termux)
  (in the background)                     │
         │                                ▼
         └──────────────▶ td tick ◀── td-tick --alarm
                             │
              scan ~/tasks/*.md, fire what is due ──▶ termux-notification
                             │
                             ▼
              arm the alarm for the next reminder
```

There is one alarm, set for the earliest reminder still to come (its time
minus the lead) that hasn't fired. Every tick works it out again from the
files, so adding, moving or closing a reminder just moves the alarm, and
td keeps no list of alarms to keep in step. When the alarm goes off, its
tick fires what is due and arms the next one, so the chain walks through
every reminder in order.

The alarm comes from `bin/TdAlarm.java`, which `td install` builds into
`~/.cache/td/td-alarm.jar` (see [Quick start](#quick-start)). td runs it
under `/system/bin/app_process` as Termux, the way Termux's own `am`
command runs, and it asks Android's alarm service for a
`setExactAndAllowWhileIdle` alarm owned by Termux: exact to the second,
allowed while the phone sleeps, and with no status-bar icon. Termux targets
an old Android version (SDK 28), so Android 12 asks for no exact-alarm
permission. When the alarm goes off, Termux runs the shim in the background
with `--alarm`. The tick takes Termux's wake lock with `termux-wake-lock`
while it posts the notification and arms the next alarm, then releases it with
`termux-wake-unlock` (which also releases a wake lock you took yourself). Only
one `setExactAndAllowWhileIdle` alarm is armed at a time so Android Doze's
9-minute per-app alarm throttle cannot defer the tick.

Helix's `td-save` language server runs a tick after a successful write to
the inbox or a Markdown task file, and reports arming failures in Helix via
an LSP warning. It also refreshes the latest agenda
view using its current sort and filters (`agenda.md` displays `# ALARM ERROR`
whenever the last arm failed, until an arm succeeds). Save after editing a reminder by
hand or with `space , s`, `+`, or `-`.

The agenda keys and `td` commands that write tasks directly also queue a
background tick. Opening the agenda re-arms the alarm after a reboot.
Ticks take `~/.cache/td/tick.lock` to avoid firing the same reminder twice.

The shim is `~/.config/helix/bin/td-tick`, which `td install` writes:

```sh
#!/bin/sh
exec /data/data/com.termux/files/usr/bin/python3 /data/data/com.termux/files/home/.config/helix/bin/td tick "$@"
```

It holds no settings (a tick from the alarm doesn't see `.bashrc`
exports): the defaults live in `td`, so re-running `td install` changes
nothing else. `td uninstall` cancels the alarm and removes the shim.

Each tick:

1. **Scans** `$TL_DIR/*.md`, plus `$TD_FILE` if it lives elsewhere, for the
   times that can fire (above).
2. **Records** each time not yet due (minus the lead) in `scheduled`.
3. **Fires** each time that is due (minus the lead), not yet in `fired`,
   and in `scheduled` or added since the previous tick, then adds it to
   `fired` and saves this tick's time in `last-tick`.
4. **Arms** the alarm for the earliest time still to come, or a minute from
   now when a notification failed, or cancels it when nothing is left. A
   failure to arm goes to `alarm.log`, and `td tick` in a shell prints it.

The notification is titled `TODO`. For an inbox bullet its text is the bullet's
text; in a task file it is `<line words> [<file stem>]`, falling back to the
file's first heading (or stem) when the line has only a stamp. It plays the
notification sound, and tapping it opens the original file at the
reminder's current line with `~/bin/hx` in a new foreground Termux session.
The tap action calls `td open-reminder` with the original path, line number,
and a snapshot of the reminder line. It reads the saved file again and
prefers an exact line match, then the same task text and stamp, then the
same task text with dates, repeaters and tags ignored (and checkbox state
on bullets ignored). Thus inserting lines above a reminder or advancing a recurring
date still finds it. When several matches remain, it chooses the one
nearest the original line; when none remain, it uses the original line,
clamped to the current file length. It does not follow renamed or moved
files, and a missing file is not recreated. This calls Termux's own service;
`allow-external-apps` and `~/bin/termux-file-editor` are not needed.
Notifications already posted before this change keep their old tap action;
test a fresh one with `td fire ~/tasks/todo.md`.

## The agenda

`space , a` writes `~/.cache/td/agenda.md` and opens it:

```
# td VIEW ONLY (status keys change the task itself; space , p goes there): [ ] todo  [Y] today  [A] active  [W] waiting

# TODAY

- [Y] pay rent

# RESCHEDULE

- call jon [2026-10-15 Thu 10:00]  ~/tasks/todo.md:3:25

# ACTIVE

- [A] refactor td parser (*)
  - [ ] benchmark old vs new

# TODO

- [ ] call jon [2026-10-15 Thu 10:00]

# WAITING

- [W] renew passport (*)

# ORPHANS

- old-task (*)
```

- RESCHEDULE rows, after TODAY, are reminders that went off and still
  wait: the task is open and the date unchanged. A line with a `++`/`.+`
  repeater isn't listed: it reminds you again at its next time. A
  row is the reminder's line (`trip: book taxi 2026-10-20 10:00` for one in a task file), oldest
  first, ending in `path:line:col` with the column on the date's day. So
  `space , p` puts the cursor there, for `+`/`-` to move the date (or move off the
  stamp first before pressing `space , s` to set it to today, since `space , s`
  on a stamp only fixes its weekday); if the file changed since the agenda
  was built, it finds the line again. A row goes once its date is in the
  future again or its task is done. The task keeps its row in its group
  too, and that row takes `space , x` and the status keys: RESCHEDULE rows
  have no checkbox, so those keys pass them by. `space , a`,
  `space , A`, and the tag-filtered view (`space , p` on a `- #tag (N)` header) show RESCHEDULE.
- Bullet rows are todo.md's open bullets, ` (*)` when the task has its own
  file. They carry no path: `space , p` finds the row's line in todo.md
  (same state and text). If todo.md changed since the agenda was built and
  nothing matches, it stays put; `space , a` rebuilds.
- Subtask rows: under an open task with its own file (a ` (*)` bullet or
  a file task), indented, that file's open bullets, `[ ]`, `[Y]`, `[A]`
  and `[W]`, at any indent and in file order; not empty ones, or a running
  `tl` entry (`- [ ] 2026-10-13 13:00 -`). A row carries no path: being
  indented makes it a subtask, and the task row above it names the file,
  where the bullet with the same state and text is found. So `space , p`
  goes to its line, and the status keys and `space , x` change it there,
  as they do in the file (a repeater moves its date). If it isn't in the
  file now, `p` stays and the keys only rebuild. The keys pass the cursor's
  line (`--row`), so the same subtask under two tasks is told apart.
  `space , N` refuses them: rename a subtask in its file.
  Active (`[A]`) subtasks of open tasks are also listed unindented under
  `# ACTIVE` as `- [A] <parent>: <text>  <path>:<line>:<col>` (in `space , a`,
  `space , A`, `--tag`, and `--state active`), so they are visible without
  unfolding. On those rows `space , p` jumps to the subtask's line, the
  status keys and `space , x` change it there, and `space , N` refuses them.
- Subtask rows start folded under their task's row, shown as `⋯ N lines`
  (N open subtasks): `za` on the task's row unfolds and folds them, `zR`
  unfolds all, `zM` folds all. `space , a` and `space , A` fold them all
  again; a status key's rebuild keeps a task you unfolded open, and a jump
  or search onto a hidden row unfolds it. The fold comes from
  `runtime/queries/td/folds.scm` (only in a file that starts with the
  agenda's `# td VIEW ONLY`, so nested bullets elsewhere don't fold) and the keys'
  `fold_all`. Both need an hx that folds (helix main-kuba). Another hx
  ignores the query but refuses the whole config over `fold_all` ("Bad
  config: … No command named 'fold_all'", then Helix's default config):
  take `"fold_all"` out of `a`, `A`, `g`, and `G` there, and the agenda works
  unfolded.
- File-task rows (listed under their status) and orphan rows (files with
  no bullet and no status) end in ` (*)` too, with no path: `space , p`
  finds the file, a file task's by its heading's title and state, an
  orphan's by its name (`~/tasks/old-task.md`).
- Order within a group: newest added first (`space , a`; when `td` first
  saw the task, in `~/.cache/td/added`), or most recently changed first
  (`space , A`; the bullet's line in `~/.cache/td/changed`, or its file's
  modification time).
- `space , D` lists the done tasks instead, under `# DONE`: `[x]` bullets
  and file tasks whose heading is `# [x] title`, most recently changed
  first. The keys work on its rows as on the agenda's: `space , x` takes a
  task back to todo.
- `space , g` (newest added first within each state) and `space , G` (most
  recently changed first) open the agenda grouped by tag under `# TAGS`:
  `- #tag (N)` headers sorted alphabetically, with each tag's open and done
  tasks indented under it (open tasks first in state priority, then done
  tasks, ordered by the active sort; ignored `[!]` tasks stay hidden) and
  folded closed (`za` toggles a tag). The tag named by the group header is
  hidden on its task rows; other tags stay visible, and the source keeps all
  its tags. Tasks carrying multiple tags appear under each tag. Pressing
  `space , p` on a `- #tag (N)` header switches the agenda to
  `td list --tag tag`, showing the state-grouped agenda (`TODAY`,
  `RESCHEDULE`, `ACTIVE`, `TODO`, `WAITING`, and `DONE`) filtered to
  that tag; on an unfolded task row, `space , p`, `space , P`, `space , N`,
  `space , x`, and the status keys work as in the main agenda, and status
  rebuilds keep the active `--by-tag` or `--tag` view. `space , a` / `A`
  clears the tag filter.

The agenda is a view: it is always built from todo.md and the task
files, never edited. `td` writes it read-only (0444), replacing it by a
rename so Helix still reloads it; Helix shows `[readonly]` and refuses
`:write`.

The status keys and `space , x` still work on its rows, by changing the
task where it lives: a bullet row sets its todo.md bullet (and its own
file's heading follows), a file-task row sets that file's `# [S] title`
heading. Then `td` rebuilds the agenda with the options it was opened
with (`~/.cache/td/agenda-args`, so `space , A`'s order stays), and Helix
reloads it; the row itself is never written. `+`, `-`, `space , s` and
`space , P` leave rows and tasks alone. `space , q` (or `space , space`)
adds a new task at the top of todo.md, `space , Q` at the end. For anything else, `space , p` to the task. How the keys manage this is in
[keys.md](keys.md#how-the-keys-are-built).

## Recurring tasks

A repeater after the stamp, `++Nu` or `.+Nu` (N ≥ 1, u = `h`|`d`|`w`|`m`|`y`),
makes a bullet repeat. Marking it done (`space , x`) moves the date instead
and resets it to `[ ]` (from `[Y]`/`[A]`/`[W]` too); the rest of the line is kept.

```
- [ ] pay rent 2026-10-01 Thu 09:00 ++1m        # → 2026-11-01 Sun 09:00
- [ ] water plants 2026-09-15 Tue 07:30 .+2w    # → today + 2 weeks, 07:30
- [ ] standup 2026-10-10 Sat 09:00 ++1w         # weekly at the same hour
```

| repeater | new date |
|----------|----------|
| `++Nu` | **anchored**: the first of old date + N, 2N, 3N... units that is after `max(now, old)` (so `++` steps at least once even when the stamp is already in the future). Missed cycles don't pile up, and "rent on the 1st" stays on the 1st however late you tick it |
| `.+Nu` | **floating**: today + N units, at the stamp's time. "Water the plants about 2 weeks after I last did" |

Until you mark it done, it reminds you again at each of its times: the
date, the date + N units, + 2N, and so on.
`pills 2026-10-10 Sat 12:00 ++1d` left open fires again on the 11th at
12:00, and every day after.
`td` never writes the file for this (it works the times out on each tick),
so a buffer with unsaved changes is safe. After the phone has been off
for a while, you get one notification for the latest time it missed, not
one for each.

Hours (`h`) are different: `++Nh` is a reminder that repeats every N hours
until done, not a task that comes back, so `space , x` marks it `[x]`
and the date stays.

```
- [ ] stretch 2026-10-16 Fri 09:50 ++1h         # 09:50, 10:50, 11:50... until [x]
```

A task file with no todo.md bullet (a file task) repeats by its own date:
the date and repeater on a line that isn't a bullet, or on the heading.
`space , x` on its agenda row moves every such date in the file, and the
heading stays `# [ ]`; on the date's line it moves that date. Bullets in
the file are subtasks with dates of their own.

```
# [ ] haircut
2026-12-15 Tue 11:50 ++2m                       # → 2027-02-15 Mon 11:50

1mm at the back
```

On the heading inside the file, `space , x` moves only a date on the
heading line: the key gets that line alone, so with the date on another
line it leaves the task as it is.

Months clamp the day: Jan 31 + 1m → Feb 28/29; Feb 29 + 1y → Feb 28. Each time
is counted from the date in the file, as the reminders are, so a Jan 31 `++1m`
done in March is due Mar 31; but once a done has moved it to Feb 28, the 28th
is the date it counts from. The
repeater must be a word of its own: `C++1d` and `++1days` are text, and so
is `++0d` (it would never move), so those lines are just marked done.
`space . x` ignores repeaters.

## Commands

| command | does |
|---------|------|
| `td install` | build the alarm helper, write the `td-tick` shim, arm the next reminder |
| `td uninstall` | cancel the alarm, remove the shim |
| `td tick` | scan, record future times, fire due ones, arm the alarm for the next one; `--alarm` (from the alarm) takes and releases Termux's wake lock |
| `td list [--state todo\|today\|active\|waiting\|done\|all] [--sort added\|modified] [--tag TAG] [--by-tag]` | write the agenda to `~/.cache/td/agenda.md` and stdout, and the options to `~/.cache/td/agenda-args` |
| `td promote [--from PATH:LINE]` | stdin: a line. Create or reuse the bullet's task file (not from the agenda; a task named `todo`, whose file would be the inbox or the file it is in, stays as it is), print its path and keep the bullet in `~/.cache/td/cut` for the standalone cut filter |
| `td promote --cut - [--file PATH]` | Standalone filter on the whole buffer. In todo.md, append the lines below the kept bullet to its task file with their shared indent removed. Stop at the next checkbox at the same or shallower indent or the end of todo.md. For other files, return stdin unchanged |
| `td day [--from PATH:LINE]` | stdin: a line. keep a bullet's place in `~/.cache/td/day` (not from the agenda or day.md), then print where the key ends, the same line, and write it to `~/.cache/td/open` |
| `td day --cut - [--file PATH]` | Standalone filter on the whole buffer. Move the kept bullet and its section (its notes, time entries and sub-todos, up to the next todo not under it or a heading, one right above a time entry excepted) to the end of `~/tasks/day.md`, without the bullet's indent, with a `[ ]` or `[x]` bullet made a `# heading` of its words, and all under it, with the entry, in a code fence (see keys.md for what stays a bullet), ended by a zero-minute time entry at this minute (for `space , l`), and write the line it was on to `~/.cache/td/open`; anywhere else, stdin back as it was |
| `td jump [--from PATH:LINE]` | stdin: a line. Print where `space , p` goes (task files, agenda rows, or the week summary view `~/.cache/tl/summary.txt`) and write it to `~/.cache/td/open` |
| `td toggle S [--from PATH [--line N \| --row N]]` | toggle the line's state between `[ ]` and `S` (a name like `waiting` works too); stdin to stdout, or with `--line` the file on disk. On an agenda row, the task it shows changes instead, and the agenda is rebuilt; `--row`, the row's line in the agenda, tells which task a subtask row is under. Keeps the task's other copies in step (see [keys.md](keys.md#status-keys-in-other-files)); moves a repeating date instead of marking done |
| `td set PATH LINE S` | set the checkbox at `PATH:LINE` to `S` |
| `td stamp [--restamp] [--col N]` | stdin: a line. Add a stamp, or move its date to today keeping the time; `--restamp`, or `--col N` on the stamp, only fixes the weekday |
| `td shift +N\|-N [--col N]` | stdin: a line. Move its stamp by the part under column N (the day without `--col`); on a time-log line, its date, start or end time, in `tl`'s format, duration redone; on the week summary view, the week. With `--col`, save the part's new column to `~/.cache/td/stamp-col` |
| `td inbox` | print the configured inbox path for Helix |
| `td new [--state S] [- [--above]]` | print `- [S] ` (`space , q` inserts it); with `-`, insert around stdin's first or last line and reuse an empty bullet |
| `td save-server [PID]` | LSP server (`td-save` in `languages.toml`) that applies pending/undone `P`/`ret` moves, ticks reminders, and refreshes `agenda.md` after `:w` |
| `td editor-move promote\|day PID` | stage or immediately apply a `P` or `Enter` move for Helix editor `PID` |
| `td move-result PID [PATH \| --message]` | print the post-move target path (or error message) for `space , P` / `Enter` |
| `td rename --from SOURCE:LINE NAME` | rename the task on an agenda row, or the task whose file SOURCE is: a file task's file and heading, or a bullet's todo.md text and its file (`space , N`). Prints the path for `:move`: the agenda's own, or the renamed file's, which the key's buffer then follows |
| `td rename --focus --from SOURCE:LINE` | the line `space , N` goes to first (`:goto`): `1` in a task file (its heading), else LINE |
| `td file NAME` | create the file task `~/tasks/<slug>.md` headed `# [ ] NAME` (an existing file is left alone) and print the path to open (`space , n`) |
| `td next` | print the next time due (for a status line); a repeating reminder counts at its next time |
| `td fire PATH` | fire a file's notification now (testing) |
| `td open-reminder PATH LINE SNAPSHOT` | notification tap action: find the reminder's current line in the saved file, then open it in a new foreground Helix session |
| `td test [-v]` | run the tests |

## Cache files

Under `~/.cache/td/`. The task files are the source of truth; these only
remember what `td` has seen. Reminders are keyed by (file, time, line text
without its checkbox, link, marker, stamps, repeater, or `#tag` tokens), tasks by (file, text without its link, marker, stamps, repeater, or `#tag` tokens).

None of the shared caches grow for ever. The first tick of each day drops the
`scheduled` and `stamped-now` rows more than 7 days past, `fired`
rows once their reminder has left the open tasks (its date moved, or
the task is done or deleted; until then the agenda can list it under
RESCHEDULE), and per-PID `move-*` files more than 7 days old whose Helix process has exited.
A tick has run after those times, so they can't fire again, even if the
reminder is still in a file. `alarm.log` only gets arming failures, so its
lines are kept a year. Building the agenda keeps one `added` and one
`changed` row per task that still exists. The other files are rewritten
each time.

| file | holds |
|------|-------|
| `scheduled` | times a tick saw in the future: `first_seen \t key \t due \t text` |
| `fired` | reminders fired: `due \t key \t text` |
| `last-tick` | when the previous tick ran |
| `stamped-now` | stamps `td stamp` wrote that were already due: `written \t due \t file` |
| `added` | when each task was first seen (the agenda's newest-added order) |
| `changed` | when each bullet's line last changed (`space , A`'s order) |
| `agenda.md` | the agenda, read-only |
| `agenda-args` | the `td list` options the agenda was built with, reused when a change rebuilds it |
| `agenda.lock` | `flock` lock held while rendering `agenda.md` |
| `file-links` | aliases keeping pre-tag dedicated filenames linked after tag edits |
| `stamp-col` | the cursor column for `space , s`, `+` and `-` |
| `open` | the target for `space , p` and the standalone `td jump`, `td promote`, and `td day` commands |
| `cut`, `day` | the selected bullet for the standalone `--cut` filters |
| `move-*` | per-editor state for pending moves and undoing saved moves |
| `move.lock` | `flock` lock held during `P` / `Enter` moves |
| `td-alarm.jar` | the alarm helper `td install` builds from `bin/TdAlarm.java` |
| `alarm.log` | failures to arm the alarm: `when  could not arm TIME: why` |
| `alarm-error` | most recent alarm arming error (shown under `# ALARM ERROR` in `agenda.md`, cleared on the next successful arm) |
| `tick.lock` | held while a tick runs |

## Environment

| var | default | effect |
|-----|---------|--------|
| `TL_DIR` | `~/tasks` | the task folder |
| `TD_FILE` | `$TL_DIR/todo.md` | the inbox |
| `TD_LEAD_MIN` | `0` | fire this many minutes before the stamped time |
| `TL_NOW` | (unset) | fake clock, `YYYY-MM-DD HH:MM`, for tests |
| `TD_DRY_RUN` | (unset) | `1` prints `would fire: …` and `would arm: …` instead of notifying and arming (still updates `fired`, `scheduled`, and `last-tick`, so use a temporary `HOME` when testing) |
| `TD_TERMUX` | detected | `1` on Termux (its Python lives under `com.termux`), else `0`. Reminders (`tick`, `install`, `uninstall`, `fire`) need it; elsewhere they refuse and only the reminders are off |

## Failure modes

- **Reboot, or Termux force-stopped** — the alarm is gone until the next
  tick (open the agenda), which fires what came due meanwhile, late, and
  arms it again.
- **Termux put to sleep** — Android, and Samsung especially, can stop a
  sleeping app's alarms. Keep Termux and Termux:API unrestricted (see
  [Quick start](#quick-start)).
- **A failed arm** (helper missing, Android refused): logged in
  `~/.cache/td/alarm.log`, and the chain stops until the next tick
  arms it. `td tick` in a shell prints the error.
- **DST spring-forward (02:30 skipped)** — fires at 03:30, when the
  alarm's absolute time comes round.
- **DST fall-back (02:30 twice)** — `fired` makes it fire once.
- **A renamed bullet** — its task file becomes a file task or an orphan;
  rename the file to the new slug (or the bullet back) to relink.
- **Tap does not open Helix** — check that `~/bin/hx` exists and is
  executable. If Android keeps Termux in the background, allow Termux to
  *Display over other apps* in Android's app settings. Old notifications
  that show `TermuxFileReceiver` still use the previous `termux-open`
  action; dismiss those and test a fresh notification.
