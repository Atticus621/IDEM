# Changelog

All notable changes to **24h Time Blocks** are documented here.
The app follows [Semantic Versioning](https://semver.org/): `MAJOR.MINOR.PATCH`.
The persisted/backup data format has its own integer `SCHEMA_VERSION`.

## [0.10.0] — 2026-12-06

### Added
- **Month calendar + heat map** — the Calendar tab switches between the week
  grid and a Monday-first month grid. Each day is tinted from near-white to
  red according to the scheduled hours that day (overlapping events count
  once), with the event count and duration shown in the cell. Tap a day to
  jump to its week.
- **Habit target counts** — daily tasks and positive goals have a configurable
  target (default 1). Reaching the target marks the item complete, and extra
  taps keep increasing the count. Negative habits have a per-day limit and are
  highlighted once today's records exceed it.
- **Habit editing** — rename any daily task, goal or negative habit and change
  its target/limit and label from the row's pencil button.
- **Habit labels** — habits use their own label set (Study, Exercise, Phone,
  Reading, Health by default), completely separate from Time record labels.
  Labels can be added, renamed, recoloured and deleted from the Habits page.

### Data
- **Schema v8**: daily tasks gain `target` / `counts` / `labelName`, positive
  tasks gain `target` / `count` / `labelName`, negative habits gain `limit` /
  `labelName`, and backups include `habitLabels`. Older data and backups load
  with a target of 1, no counts and no labels.

## [0.9.0] — 2026-12-06

### Added
- **Apps tab** — daily screen time, a 24-hour usage distribution chart and
  per-app foreground time, built from Android's on-device usage statistics.
  Requires the one-time "Usage access" grant; the history is stored only in
  IDEM. A daily alarm refreshes the snapshot even on days the app is not
  opened.

### Data
- **Schema v7**: adds `usageDays` (per-day total, 24 hourly buckets and per-app
  durations). Older data and backups load with no usage history.

## [0.8.0] — 2026-12-06

### Added
- **Record durations** — every record shows how long it lasted (e.g. 07:00
  Phone → 10:00 Study means Phone lasted 3h). The latest record has no
  successor and keeps counting live; the ring centre shows the current
  activity and its elapsed time.
- **Cross-day `～` rows** — an activity that crosses midnight appears at the
  top of each following day with its original year/month/day and a day counter
  (`Day 1`, `Day 2`…), so multi-day spans stay readable. The rows are derived,
  not stored.
- **Today buttons** on Time and Habits jump back to the current day, matching
  Week.
- The quick-add notification now shows the activity currently in progress and
  its elapsed time; it refreshes immediately when records change and every 30
  seconds while the process is alive.
- Settings is grouped into collapsible sections (App & updates, Backup, Quick
  add, Schedule), so the page no longer lists every action at once.

### Changed
- Daily tasks are anchored to their creation date: a task added today no longer
  appears as unfinished on earlier days; it applies today and onward.

### Data
- **Schema v6**: daily tasks store `createdDate`. Existing tasks are migrated
  from their earliest completion date (or the upgrade date if never completed),
  and old backups are backfilled on import.

## [0.7.0] — 2026-12-05

### Added
- **Lock-screen quick add**: an optional ongoing notification opens a small
  `showWhenLocked` card over the keyguard. Pick a main label and an optional
  sub-label, then Save records the current time immediately.
- Settings → Quick add toggles the notification and walks through the two
  required permissions (notifications + "Display over other apps").
- The notification is restored after reboot / app update when enabled.

### Notes
- The overlay permission is required by Android to start the card from a
  lock-screen notification action; IDEM does not draw a persistent floating
  bubble. Notification actions use a broadcast → `showWhenLocked` activity so
  a secure lock screen does not force a PIN prompt first.

## [0.6.1] — 2026-12-05

### Added
- `docs/SCHEDULE_FORMAT.md`: native schedule JSON and ICS reference, sample
  files under `docs/examples/`, and a Python generator.
- Settings → Schedule → **Native JSON format** shows a copyable template.

### Fixed
- A newly created time record scrolls into view instead of being left below the
  fold; the ring and "Latest" label refresh immediately after saving.

## [0.6.0] — 2026-12-05

### Changed
- The Time Ring's unmarked segments are neutral grey instead of blue.
- Time records are listed oldest-first, so a newly added record appears at the
  bottom of the list.
- Daily tasks show the time they were checked off; one-time goals show their
  creation time (and completion time once done).
- Settings → Schedule buttons are fully in English (no mixed Chinese labels).

### Data
- **Schema v5**: daily tasks store `completionTimes` (`yyyy-MM-dd` → epoch
  millis). Schema-v4 data and backups still load; earlier completed dates keep
  working and simply show no time.

## [0.5.0] — 2026-12-05

### Changed
- Re-architected into layers: Compose screens → per-screen ViewModels →
  repositories → codecs/`KeyValueStore` → SharedPreferences.
- Record, Week and habits screens now share repository `StateFlow`s instead of
  one 750-line `AppState` god object.
- Pure domain rules extracted to `domain/` (ring segments, week layout, time
  validation, record queries, version comparison) with 64 JVM regression tests.
- UI state survives configuration changes via ViewModels; cross-screen
  notices/confirmations go through one `FeedbackState`.

### Fixed
- Daily-task completion dates are normalized to padded `yyyy-MM-dd`, so
  single-digit days no longer fail their `done` check (legacy unpadded keys are
  migrated on read).
- An intentionally emptied label list no longer reappears after a restart.
- ICS import now unescapes `,` `;` `\` and `\n`, so exported titles round-trip.
- Editing/deleting a Week event always cancels its old reminder before the new
  schedule is applied.
- A malformed or too-new backup is validated fully before any data is replaced.

### Data
- No schema change (`SCHEMA_VERSION` stays 4); all existing data and backups
  keep loading through the tolerant codecs.

## [0.4.0] — 2026-12-05

### Added
- Update download progress percentage in Settings.
- Event location field (name@location), optional and free-text.
- Optional "30 minutes before" notification reminder per event.
- Week category management: add / rename / recolor / delete categories.

## [0.3.6] — 2026-12-05

### Changed
- Week events render as a single continuous block; the name is centered and
  wraps across the whole block, so long names fit.

## [0.3.5] — 2026-12-05

### Fixed
- Multi-hour week events now draw as one seamless block (grid lines render
  behind the event) and show their name only once, in the top cell.

## [0.3.4] — 2026-12-05

### Fixed
- Multi-hour week events now render as one continuous rounded block with no
  seam at hour boundaries (only the outer corners are rounded).

## [0.3.3] — 2026-12-05

### Changed
- Settings is now a bottom tab alongside Time / Week / Habits, instead of a
  dialog opened from the header gear.

## [0.3.2] — 2026-12-05

### Fixed
- Week events now span every hour cell they cover (e.g. 07:00–13:00 fills
  cells 07:00–12:00) instead of only the starting cell.

## [0.3.1] — 2026-12-05

### Changed
- Week events open an edit dialog when tapped (instead of deleting directly);
  the dialog includes a delete button. Overlapping events show a picker to
  choose which one to edit.

## [0.3.0] — 2026-12-05

### Added
- **Schedule import/export** in Settings: own JSON format, ICS, and one-click
  import from the system calendar (incremental), plus a one-click clear.
- **Overlapping events** in the Week view render stacked with the latest import
  on top and a count badge in the bottom-right corner.

## [0.2.0] — 2026-12-05

### Added
- Week calendar gets its own label set (考试 / 竞赛 / 课程 / 实验); events show
  only their name and are coloured by the chosen category.
- Events are created with an explicit start + end time (no duration); the start
  defaults to the tapped cell's start time.

## [0.1.1] — 2026-12-05

### Fixed
- Editing a record now reuses the same dialog as adding one (label picker +
  time). The time defaults to the record's own time, and the color follows the
  chosen label instead of being a separate override.

## [0.1.0] — 2026-12-05

### Added
- **Coloured time segments** — the Time Ring is covered by the colour of the
  active label. Each segment runs from one record to the next (or to now), and
  the last record's colour carries across midnight, so 23:45 "Sleep" stays grey
  until the next record.
- **Edit record labels & colour** — the edit dialog now changes main label,
  sub-label, segment colour, date and time, and the ring updates immediately.
- **Daily-task history** — completion is stored per day; the Daily tab can
  browse any past day's completion (read-only) and keep editing today's.
- **Self-update** — Settings → Check for updates checks the GitHub releases and
  downloads + installs a newer APK directly.

### Data
- **Schema v4**: daily tasks store `completedDates` (per-day history) instead
  of a single resetting `done` flag.

## [0.0.0] — 2026-12-05

### Changed
- **App renamed to IDEM** (launcher label and in-app header).
- **New launcher icon**: blue gradient clock with a 24-hour ring, supplied as
  adaptive icon (+ monochrome layer) and legacy PNGs for all densities.
- Shortened the Time Ring center hint so it no longer crowds the hour labels.

## [2.1.0] — 2026-12-04

### Added
- **Main → sub-label hierarchy**: each sub-label now belongs to one main
  label. Choosing a main label limits the sub-label picker to its own
  children (e.g. Study → Class / Practice, Rest → Break / Walk).
- Sub-labels cannot be chosen until a main label is selected.
- **Tappable week range** in the Week Calendar: tap the date range to open a
  date picker and jump directly to any week.
- Legacy sub-labels without a parent appear under **Unassigned**; tapping one
  links it to the current main label (no data is lost).

### Fixed
- Week Calendar now **fits all 7 days across the phone width** (no horizontal
  clipping) and scales hour rows so the full day fits vertically; it still
  scrolls on very small screens.
- Calendar event chips scale with row height and show `Main · Sub`.

### Data
- **Schema v3**: `Label` gains `parent` (empty for mains). schema v2 backups
  and installed data load unchanged; old sub-labels become "Unassigned".

## [2.0.0] — 2026-12-04

### Added
- **Edit existing record timestamps** — tap the pencil on any record in the
  Time Ring list to change its date, hour and minute.
- **Versioned data format** — every backup now carries `schemaVersion` and
  `appVersion`. Imports from older schemas keep working; backups from a newer
  schema are rejected with a clear message instead of being mis-read.
- Schema migration hook in `Store.ensureSchema()` for future data changes.
- Tolerant readers: missing IDs, missing `displayTime`, and legacy numeric
  negative-behavior records are repaired on load/import.
- This changelog and a documented versioning workflow.

### Changed
- **New visual language**: clean white surfaces, blue accent, rounded cards,
  pills, buttons and dialogs with soft shadows.
- **Navigation moved to the bottom** — Time / Week / Habits now live in a
  floating rounded bottom bar.
- **All UI text translated to English**, including default labels
  (Sleep, Phone, Study, Meals, Exercise).
- Light system bars and light app theme.
- `versionCode` 1 → 2, `versionName` 1.0 → 2.0.0.

### Data
- **Schema v1**: original flat format (no version field).
- **Schema v2**: adds `schemaVersion` + `appVersion` on export, stable
  fallback IDs, and more tolerant parsing. All v1 data and backups remain
  readable.
- **Schema v3**: sub-labels reference their main via `parent`; old data still
  loads and can be linked from the picker.

---

## Versioning workflow

- `versionName` / `AppInfo.VERSION` — user-facing release number.
- `versionCode` — must increase by at least 1 for every published build.
- `AppInfo.SCHEMA_VERSION` — increment only when the JSON shape changes in a
  way that older readers cannot handle. When you bump it:
  1. Add a migration step in `StoreSchema.ensure()`.
  2. Keep the `data/local/*Codec` parsers tolerant of both old and new shapes.
  3. Update the **Data** section here.
- Tag releases in git, e.g. `git tag -a v2.0.0 -m "24h Time Blocks 2.0.0"`.
