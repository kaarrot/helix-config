# Route every messy day through td and tl

Each of your four situations has a short key path, and the semantics come from four rules that cut across all of them. **An event is three different things**: time spent (`space , i` then `o` or `O`), something at a clock time (`q`, `s`, `+`/`-`, `:w`, `a`), or something that just happened (a zero-minute `i`+`O` entry, or an `s` stamp). **A quick one-off** is `space , q`, type, `:w`; you finish it with `x` and park it with `space , Enter`. **A long task** starts as that same bullet, collects column-0 notes and `i` entries beneath it, then graduates with `P` into `~/tasks/<slug>.md`. **A recurring task** is a bullet with a hand-typed `++Nu` or `.+Nu` inside its stamp, which `x` advances instead of completing. The system rests on four facts: the agenda is a read-only view refreshed from disk by `td` commands and `td-save`; a dated line is a reminder or a time entry depending on whether `date time -` starts it; only one timer runs across all files; and the link between a bullet and its file is the tag-independent slug of the bullet's text. All keys below are `space ,` then the letter unless noted. See [review-261202.md](review-261202.md) for the 2026-12-02 integration evaluation and [keys.md](keys.md) / [agenda.md](agenda.md) for the full reference.

## Pick the workflow by what you want back later

| Situation | Use | You get back |
|---|---|---|
| I spent time on something | `i`, later `o` or `O` | Per-day, per-file totals in `l` / `L` |
| Something happens at a clock time (call at 15:30) | `q`, `s`, `+`/`-`, `:w` | A notification at that minute; RESCHEDULE row after |
| Something just happened, I want a dated line | `i` then `O`, or `s` on a line | A zero-minute entry with a heading, or a bare stamp |
| Quick one-off (call the bank) | `q`, type, `:w`; `x` when done | One agenda row |
| One-off with a nudge | the above plus `s`, `+`/`-` on the bullet | Notification; RESCHEDULE row until done |
| Task with notes, steps, hours over days | `q`, notes, `i`, then `P`; or `n` if you already know it is a project | A task file with subtasks, time, folded under `(*)` in the agenda |
| Repeats on a fixed date (rent on the 1st) | stamp + `++1m`, typed by hand | Fires every cycle; `x` moves the date |
| Repeats from when I last did it (plants) | stamp + `.+2w` | `x` sets today + 14 days |
| Nag me hourly until done | stamp + `++1h` | Fires round the clock until `x` |

## One screen of keys, and how saves work

| Keys | Does | Saves? |
|---|---|---|
| `q` / `Q` / `space` | New `- [ ] ` at top / bottom of `$TD_FILE` (`todo.md`), insert mode; works from anywhere | No (`:w` triggers `td-save`) |
| `n` | Prompt `# name: `, creates `~/tasks/<slug>.md` headed `# [ ] name`, no bullet | Creates + refreshes agenda |
| `s` | Append `[now]` stamp, or move a stamp's date to today (on a stamp: fix weekday) | No |
| `+` / `-` (plain normal mode) | Shift the stamp part under the cursor (year, month, day, hour, 5 min); on a time entry shift its date/start/end | No |
| `a` / `A` / `D` | Agenda by first-seen / by last change / done only | Rebuilds from disk + ticks |
| `g` / `G` | Agenda grouped by `#tag` (`- #tag (N)` headers), folded, by first-seen / last change | Rebuilds from disk + ticks |
| `p` | Go to the task: agenda row to `todo.md`; `- #tag (N)` header to `--tag` view; bullet to its file; RESCHEDULE row to stamp's day | No |
| `x` (= `, x`) | Done; on a `++`/`.+` line moves the date instead | Yes |
| `, y` `, a` `, w` `, space` | Today / active / waiting / back to `[ ]` (press twice to return to `[ ]`) | Yes |
| `i` / `I` | Clock in at end of file/section (`i`) or at cursor (`I`), ending every running entry anywhere | Yes |
| `o` / `O` | Jump to running entry (`o`) or clock out in insert mode on a `# ` heading above the entry (`O`) | `o` no; `O` saves before you type, so `:w` after |
| `u` / `r` | Refresh `= 1h 15min` on line/selection (`u`) / 9 recent files (`r`) | No |
| `l` / `L` | 14-day popup / this week in read-only buffer (`-`/`+` step weeks; `Scheduled:` shows upcoming/repeating tasks) | Yes |
| `P` | Give the bullet its own file; its section moves there (deferred safely on dirty buffers via `td-save`) | Yes (or waits for `:w`) |
| `Enter` | Move bullet and section to end of `~/tasks/day.md` (plain `[ ]`/`[x]` become a folded `# heading` + code fence) | Yes (or waits for `:w`) |
| `N` | Rename task, file, and bullet together (from an agenda row or inside a task file) | Yes |

**Where things live.** `$TD_FILE` (default `~/tasks/todo.md`) is the inbox and source of truth: bullets, column-0 notes under them, time entries under them. `~/tasks/<slug>.md` is an optional per-task file found by slugifying the bullet text (`#tag` tokens, stamps, and repeaters excluded from `<slug>`). `~/tasks/day.md` is where `Enter` parks things. `~/.cache/td/agenda.md` and `~/.cache/tl/summary.txt` are read-only views (`0444`) that are thrown away and rebuilt; never edit them.

**Save-triggered refresh & arming.** Helix attaches the `td-save` LSP (`languages.toml`) to `markdown`, `plaintext`, and `td` buffers. Saving (`:w`) `$TD_FILE` or any `~/tasks/*.md` file automatically runs `td tick` (arming the next exact Android alarm) and refreshes `~/.cache/td/agenda.md` using the last view options (`~/.cache/td/agenda-args`). Commands like `q`, `Q`, `s`, `+`, and `-` only modify the buffer, so just `:w` when done.

## 1. An event is three different things

### 1a. Time spent: clock in, clock out, name it

1. In the task's file, or in `todo.md` with the cursor anywhere in the todo's section: `space , i` (or `space , I` to place the entry at the cursor line / directly below it). A line `YYYY-MM-DD HH:MM - ` is added, the file is saved, and you land in normal mode at its end (`A` to type a note). In a task file `i` appends at the last line; in `todo.md` it goes at the end of that todo's section, indented like the todo.
2. Switching task: press `i` (or `I`) in the other file or on a task row in the agenda. The old entry is closed at that minute, with no heading. To name what you did first, press `O` before `i`.
3. Stop and write what you did: `space , O` ends the running entry in its own buffer, saves it, and leaves you in insert mode on a `# ` heading right above it (or ` - ` on an existing heading). Type what you did, Esc, **`:w`**.
4. Look: `o` echoes `"running since HH:MM"` and jumps to the running entry; `l` is a 14-day popup; `L` is the week in a read-only buffer (`~/.cache/tl/summary.txt`) where `-`/`+` step weeks and `p` jumps to logged entries or `Scheduled:` items.

**Before / after** (pressing `O` at `14:05`, typing `outline`, saving):
```markdown
# B                                      # B
notes                                    notes
2026-10-09 13:00 -  writing              # outline
                                         2026-10-09 13:00 - 14:05 = 1h 05min  writing
```
**What you see** in `l`: a day line with the total, one line per file (`todo   1h 45min`), and the headings or parent todos as bullets under it (`- prep slides`). `"Still running:"` is listed first; `"Check by hand:"` last.

**Messy cases**
- **Forgot to clock out.** The entry stays running however old. When you press `i`/`I`/`O`, an entry that has run over 12 h is closed one minute after it started (`01:00 - 01:01 = 0h 01min`), since entries have no end date. Fix it by hand (type the real end, then `u` on the line; or use `-`/`+` on the end time in 5-minute steps). You cannot record a stop on a later date.
- **Two running.** `i`/`I` ends all of them; `O` ends only the one started last.
- **Stale `= …`.** The summary ignores it and recomputes from the times. `u` refreshes `= …` and normalizes dashes and spacing.
- **`i` / `I` on the agenda** resolves task rows through `_agenda_clock_target` (same source location as `p`) before switching timers; pressing `i` on an agenda heading or `- #tag (N)` row leaves the existing timer untouched.
- **Unsaved typed entries are invisible** to `o`/`O`/`i`/`I`, which scan files on disk. A note beginning `\d{1,2}:` is flagged as unparseable. Two entries in the same file, date, start, and end are flagged `"duplicate"`.

### 1b. Something at a clock time: a stamp and the alarm

1. `space , q`, type `call dentist`, Esc.
2. `space , s` appends `[2026-10-27 Tue 14:12]` (now). A `"now"` stamp is recorded in `stamped-now` and never fires.
3. Move to the real time with `+` / `-`: move the cursor onto the hour digits and press `+` (15:12), then onto the minutes and press `+` until 15:30 (snaps to multiples of 5). Off the stamp, `+` moves one day.
4. `:w`. The `td-save` LSP runs `td tick` and arms one exact Android alarm (`TdAlarm.java`).
5. At 15:30 Termux posts `TODO` / `call dentist [2026-10-27 Tue 15:30]`. Tapping opens the file at the reminder's resolved line in Helix.
6. Afterwards the task stays open and appears under `RESCHEDULE`. Finish with `x`, or `p` on the `RESCHEDULE` row (cursor lands on the stamp's day), shift with `+`/`-`, and `:w`.

**Messy cases**
- **The dash trap.** A line that *starts* (after indent and `- `, `* `, or `- [S] `) with `YYYY-MM-DD HH:MM -` is a time entry, never a reminder. `- [ ] 2026-10-28 19:00 - call mom` never fires; in a task file `2026-10-28 19:00 - Queen's event` becomes a phantom running timer once 19:00 passes. Put stamps after the text (`call mom 2026-10-28 19:00 - bring docs`).
- **Where a stamp can sit.** In `todo.md` only on the bullet line; a dated note line never fires. In a task file, any line outside code fences fires while its bullet (or file H1) is open.
- **Advance warning** does not exist per event; set global `TD_LEAD_MIN` or add a second, earlier stamp on the same line.
- **Do not use `s` to reschedule right after `p` on `RESCHEDULE`.** `p` lands on the stamp, where `s` only fixes the weekday. Use `+`/`-` (or move off the stamp before pressing `s`).

### 1c. Something happened now: a dated line

Two idioms:
- **Zero-minute time-log entry:** `i`, then at once `O` and type the heading (gives `# teapot` / `2026-10-26 23:17 - 23:17 = 0h 00min`). Appears in `l`/`L`, at the cost of stopping any active timer.
- **Timestamped note:** `space , s` on a note line (`thursday justin did not cancelled [2026-10-15 Thu 11:09]`). Leaves any running timer alone, never fires, and appears in no summary.

## 2. A one-off is q, type, :w, and a way out

1. `space , q` from any buffer opens `$TD_FILE` (`todo.md`) with `- [ ] ` on line 1 in insert mode. Type, Esc, **`:w`** (`Q` adds at the bottom; `space , space` repeats `q`). Pressing `q` again when line 1 is an empty `- [ ] ` reuses it.
2. Notes: Enter twice, then type at column 0. Do not start a note line with `# ` (it ends the todo's section) or `- [ ] ` (it becomes its own todo).
3. Nudge: `s`, then `+`/`-`, on the bullet line itself, then `:w`.
4. View: `space , a` (`TODAY`, `RESCHEDULE`, `ACTIVE`, `TODO`, `WAITING`, `ORPHANS`), `A` (recently changed), `D` (done), or `g`/`G` (grouped by `#tag`). `[Y]` is a hand-set flag with no date logic and never expires.
5. Finish: `x` on the bullet or agenda row marks `[x]`, hides it from `a`/`A`, and shows it in `D`. To move it out of `todo.md` with its notes and time: `space , Enter`.
6. Standalone project: `space , n`, type the name, Enter. Creates `~/tasks/<slug>.md` with `# [ ] name` and opens line 2.

**Messy cases**
- **Done is not gone.** There is no purge or trash; `Enter` moves finished sections to `day.md`. `[!]` has no key; typed by hand it hides the task from every view (including tag views) and silences its reminders.
- **`Enter` moves and archives plain bullets.** `[ ]` and `[x]` bullets without stamps become `# heading` + a folded code fence containing their notes and a zero-minute time entry, so their notes do not show as subtasks and archived stamps do not schedule reminders. Open bullets with stamps or `[Y]`/`[A]`/`[W]`/`[!]` stay bullets in `day.md`, so their reminders keep firing as `<words> [day]`.
- **Delete the bullet and its notes together.** Sections are positional: deleting `- [ ] task` leaves notes beneath it attached to the todo above.
- **`x` on an agenda row** matches the first `todo.md` bullet with the same state and full text (including any `→ link`).
- **Hand-renaming a bullet** unlinks its file and resets its `added` position. Use `space , N` on the agenda row or inside the dedicated file instead (note: `N` does not rename bullets from inside `todo.md` itself).

## 3. A long task graduates: bullet, notes, clock, P

1. `space , q`, title, Esc, `:w`.
2. Notes at column 0 under it; indent sub-steps (`  - [ ] call contractor A`).
3. Clock: cursor anywhere in the section, `space , i`. `O` later adds a `# heading` above the entry inside the section.
4. Graduate: `space , P` creates `~/tasks/<slug>.md` headed `# [S] title`, moves everything under the bullet to that file, leaves the bullet in `todo.md` as the link (`(*)` in agenda), saves `todo.md`, and opens the file (`ga` / `Ctrl+o` return to the original cursor in `todo.md`). If `todo.md` had unsaved edits, `td-save` finishes the move once Helix writes it; `u`/`U` + `:w` undo or redo the move across both files.
5. Work in the file: sub-steps as `- [ ]` bullets at any indent, each with its own state. Clock with `i` in the file.
6. Waiting/reminders: `, w` on the bullet or heading, then `s` and `+` on a note line; stamps fire from any unfenced line while the task is open (`asked contractor A [plan-kitchen-renovation]`).
7. Finish with `x` on the bullet, the file's `# [S]` heading, or the agenda row. Both bullet and heading become `[x]`, and reminders in the file stop.

**Messy cases**
- **After the first `P`, clock in from the file, not from the bullet.** `i` in `todo.md` writes under the bullet (credited to `todo` in `l`/`L`). A second `P` safely appends any new notes/entries and re-syncs the heading state and tags.
- **No direct key from the file back to its bullet.** Use `space , t`, or `a` then `p` on the row.
- **State lives in two places.** `x` and `, ` keys keep bullet and heading synced; hand-typed states do not propagate, and the `todo.md` bullet controls agenda grouping and reminder eligibility.
- **Never rename a file open in another buffer** via `space , N`; that buffer retains the old path.

## 4. A recurring task is a hand-typed repeater that x advances

Syntax: a stamp with time, then `++Nu` or `.+Nu` as its own token (`N >= 1`, `u` in `h d w m y`).

| Want | Write | `x` does |
|---|---|---|
| Fixed calendar rhythm (rent, weekly review) | `++1m`, `++1w` | Steps forward from old stamp until strictly after `max(now, old)`; resets state to `[ ]` |
| From when I last did it (plants) | `.+2w` | Today + 14 days at the stamp's time; resets state to `[ ]` |
| Nag until done | `++1h`, `++5h` | Marks `[x]`, date unchanged; `x` again reopens with the same hour phase |

- **`x` always advances `++`:** pressing `x` while the stamp is still in the future skips the upcoming cycle.
- **Month-end drift:** `x` bumps from the written stamp, so `01-31 ++1m` clamped by `x` to `02-28` stays on the 28th.
- **RESCHEDULE:** repeating lines are excluded from `RESCHEDULE`.
- **Checklists do not reset:** subtask bullets inside a recurring file task keep their state across bumps.

## What the system does not do

- **No calendar or time-sorted agenda.** `TODAY` is the manual `[Y]` flag; `a` sorts by first-seen and `A` by last-modified (use `space , L` for chronological upcoming items within a week).
- **No event duration, conflict check, snooze, or notification action buttons.**
- **No complex recurrence rules** beyond `++Nu`/`.+Nu` (no weekday sets, end dates, counts, or quiet hours).
- **No link between reminder and clock.** Notifications don't start timers, and `x` doesn't stop a running timer or complete subtasks.
- **No archive purge or lifetime total per task.** `l` covers 14 days, `L` covers one week (`tl summary all` is CLI-only).
- **No key** from a task file back to its bullet, to set `[!]`, or to split/resume an entry.
- **Reminders require Termux on Android** with no periodic fallback if the alarm chain breaks (reboot/force-stop) until a Helix task save or `td` command runs. `.txt` files hold time entries only, never reminders or agenda rows.

## Traps worth knowing

- **Dash trap:** `date time -` at line start is a time entry, never a reminder. Put reminder stamps after task text.
- **Clocking in outside `~/tasks`:** `space , i` / `I` works in any writable buffer, creating an orphan entry that `tl` (`o`, `O`, `l`, `L`) never scans.
- **Forgotten clock entries:** over 12h closes as 1 minute on next `i`/`I`/`O`; check `"Still running:"` in `l` and fix by hand + `u`.
- **ASCII-only filename slugs:** non-ASCII letters (e.g., Polish diacritics) are stripped from `<slug>`, splitting words or rejecting diacritic-only names on `n`/`N`/`P`.
- **`space , N` in `todo.md` or with `%`/`}`:** `N` only renames from the agenda or inside a dedicated file (in `todo.md` it errors on Enter), and `%`/`}` in names break the macro.
- **Modified buffers during external moves:** `P` / `Enter` undo/redo or `agenda` toggles fail or conflict if the destination file has unsaved edits in Helix.
- **`TD_DRY_RUN=1` side effects:** dry-run ticks still update `~/.cache/td/fired`, `scheduled`, and `last-tick`; test with a temporary `HOME`.
