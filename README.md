# IDEM — 24h Time Blocks

**IDEM** is a calm, local-first 24-hour time-blocking app for Android. See
where the day went, plan the week, and build better habits — with a clean
white-and-blue, rounded interface.

> **Status:** pre-release (`v0.10.0`). The major version stays at `0` while the
> app is in testing.

## Features

- **Time Ring** — a 24-hour ring showing the current time and every record for
  the selected day, each label colouring its own segment.
- **Durations & cross-day spans** — every record shows how long it lasted; the
  record with no successor keeps counting live. Overnight activities appear on
  each following day as a `～` row with the original year/month/day and a day
  counter.
- **Today navigation** — one tap from Time or Habits returns to the current day.
- **Apps tab** — daily screen time, a 24-hour usage distribution chart and
  per-app foreground time. Requires the one-time Android "Usage access" grant;
  the history is stored locally in IDEM and included in backups.
- **Calendar (week + month)** — the whole week fits the phone screen; tap a
  cell to add an event, or tap an event to edit/delete it. Overlapping events
  stack with a count badge. Switch to the month grid for a heat map: days with
  more scheduled hours turn redder, and each cell shows the event count and
  scheduled duration.
- **Week categories** — every event belongs to a category (考试 / 竞赛 / 课程 /
  实验 by default) that sets its colour; add, rename, recolour or delete
  categories from the event dialog.
- **Event details** — an optional free-text location (`name@room`) and an
  optional "30 minutes before" reminder per event.
- **Lock-screen quick add** — optional ongoing notification that names the
  activity currently in progress and how long it has run; tap **Add record**
  on the lock screen to open a small card, pick a main/sub-label and save the
  current time without unlocking. Requires notification permission plus
  "Display over other apps" (used only to show the card; IDEM does not run a
  floating bubble).
- **Schedule import / export** — one-click import from the system calendar,
  or from `.ics` / `.json` files; export to `.ics` or `.json`; one-click clear.
  See [docs/SCHEDULE_FORMAT.md](docs/SCHEDULE_FORMAT.md) for the native JSON
  fields, examples and a generator script.
- **Grouped labels** — each sub-label belongs to a main label (e.g. Study →
  Class / Practice), and sub-labels can only be chosen after a main is picked.
- **Habits** — daily tasks with per-day completion history, one-time positive
  goals, and negative habits with counters. Daily/positive items have a target
  count (extra completions still count), negative habits have a daily limit,
  and every habit can be renamed, relabelled or changed from its row. Habits
  use their own label set (Study / Exercise / Phone …), isolated from Time
  labels.
- **Edit records** — tap the pencil beside a record to change its main label,
  sub-label, colour, date and time; the ring updates immediately.
- **Versioned backups** — export/import JSON with schema migration support.
- **Organized settings** — App & updates, Backup, Quick add and Schedule live in
  collapsible sections instead of one long list.
- **Self-update** — Settings → Check for updates downloads and installs a newer
  APK from the GitHub releases, with download progress.
- **Local-first** — everything is stored on-device, no account; the only
  network call is checking for updates.

## Tech stack

- Kotlin + Jetpack Compose (Material 3)
- Gradle (Kotlin DSL) + Version Catalog
- Per-screen `ViewModel`s over a repository layer; `StateFlow` is the single
  source of truth
- Pure Kotlin domain logic (`domain/`) with JVM unit tests
- Local persistence through a `KeyValueStore` boundary over `SharedPreferences`

The package layout, data-flow rules and "how to add a feature" checklist live in
[ARCHITECTURE.md](ARCHITECTURE.md). Short version: Compose → ViewModel →
Repository → Codec/Store; no business logic or storage access in UI.

## Build & test

Open the project in Android Studio, or from the command line:

```bash
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # JVM regression tests
./gradlew lintDebug
```

## Schedule file format

IDEM imports/exports a native JSON format (the app's own, versioned with the
backup) and standard ICS. The full field reference, examples and a Python
generator live in [`docs/SCHEDULE_FORMAT.md`](docs/SCHEDULE_FORMAT.md).

Ready-to-edit samples:

- [`docs/examples/schedule.json`](docs/examples/schedule.json)
- [`docs/examples/schedule.ics`](docs/examples/schedule.ics)
- [`docs/examples/generate_schedule.py`](docs/examples/generate_schedule.py)

In the app, **Settings → Schedule → Native JSON format** opens a template you
can copy directly.

## Versioning & data compatibility

| Item | Where | Notes |
| --- | --- | --- |
| App version | `build.gradle.kts` + `AppInfo.VERSION` | Semantic versioning |
| Build number | `versionCode` | Increment on every published build |
| Data schema | `AppInfo.SCHEMA_VERSION` | Integer, independent of app version |

Every export includes `schemaVersion` and `appVersion`. Import rules:

- **Older / unversioned backups** are read with tolerant parsers and migrated.
- **Same-version backups** import directly.
- **Newer-schema backups** are rejected so data is never silently corrupted.

When changing the data shape, bump `SCHEMA_VERSION`, add the migration to
`StoreSchema.ensure()`, keep parsers backward-compatible, and record it in
[CHANGELOG.md](CHANGELOG.md).

Screen-time history (`usageDays`, schema 7) is read through Android's
`UsageStatsManager` after the user grants "Usage access". Raw system events are
only retained for a limited time, so IDEM stores a local daily snapshot and
refreshes the most recent days; nothing is uploaded.

## Screenshots

| Time Ring | Week | Habits |
| --- | --- | --- |
| ![Time Ring](screenshots/v3/01_time_ring.png) | ![Week](screenshots/v3/02_week.png) | ![Habits](screenshots/v3/03_habits.png) |

| Add record | Week event | Week categories |
| --- | --- | --- |
| ![Add record](screenshots/v3/04_add_record.png) | ![Week event](screenshots/v3/05_week_event.png) | ![Week categories](screenshots/v3/06_week_categories.png) |

| Settings |
| --- |
| ![Settings](screenshots/v3/07_settings.png) |

## Prototype

`first.html` is the early browser prototype kept for design reference.
