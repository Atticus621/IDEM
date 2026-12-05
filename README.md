# IDEM — 24h Time Blocks

**IDEM** is a calm, local-first 24-hour time-blocking app for Android. See
where the day went, plan the week, and build better habits — with a clean
white-and-blue, rounded interface.

> **Status:** pre-release (`v0.1.0`). The major version stays at `0` while the
> app is in testing.

## Features

- **Time Ring** — a 24-hour ring that shows the current time and every record
  for the selected day.
- **Week Calendar** — the full week fits the phone screen; tap the date range
  to jump to any week, tap a cell to add an event, or tap an event to delete it.
- **Grouped labels** — each sub-label belongs to a main label (e.g. Study →
  Class / Practice), and sub-labels can only be chosen after a main is picked.
- **Habits** — daily tasks with per-day completion history, one-time positive
  goals, and negative habits with counters.
- **Edit records** — tap the pencil beside a record to change its main label,
  sub-label, colour, date and time; the ring updates immediately.
- **Versioned backups** — export/import JSON with schema migration support.
- **Self-update** — Settings → Check for updates downloads and installs a newer
  APK from the GitHub releases.
- **Local-first** — everything is stored on-device, no account; the only
  network call is checking for updates.

## Tech stack

- Kotlin + Jetpack Compose (Material 3)
- Gradle (Kotlin DSL) + Version Catalog
- Local persistence via a small `Store` over `SharedPreferences`

## Build

Open the project in Android Studio, or from the command line:

```bash
./gradlew assembleDebug
```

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

When changing the data shape, bump `SCHEMA_VERSION`, add the rewrite to
`Store.ensureSchema()`, keep parsers backward-compatible, and record it in
[CHANGELOG.md](CHANGELOG.md).

## Screenshots

| Time Ring | Week | Habits |
| --- | --- | --- |
| ![Time Ring](screenshots/v2/01_time_ring.png) | ![Week](screenshots/v2/02_week.png) | ![Habits](screenshots/v2/03_habits.png) |

| Add record | Grouped labels | Edit timestamp |
| --- | --- | --- |
| ![Add record](screenshots/v2/04_add_record.png) | ![Sub-labels](screenshots/v2/06_sub_picker.png) | ![Edit record](screenshots/v2/08_edit_record.png) |

| Launcher icon | Settings |
| --- | --- |
| ![Icon](screenshots/v2/10_icon.png) | ![Settings](screenshots/v2/09_settings.png) |

## Prototype

`first.html` is the early browser prototype kept for design reference.
