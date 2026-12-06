# CLAUDE.md

IDEM is a local-first Android time-blocking app (Kotlin + Jetpack Compose, Material 3).

## Commands

```bash
./gradlew testDebugUnitTest   # unit tests (64+ tests, JVM)
./gradlew assembleDebug       # debug APK
./gradlew lintDebug
```

Android Studio MCP is available (`studio`): use `build_project` after edits and
`analyze_calls` when you need real call relationships instead of grep.

## Architecture (read ARCHITECTURE.md before large changes)

```
ui Screen → ViewModel → Repository → Codec/KeyValueStore → SharedPreferences
domain/ = pure Kotlin rules with tests
```

Hard rules:

- Screens never read/write storage or parse JSON. All writes go through a
  repository in `data/repository/`.
- Repositories expose `StateFlow` as the single source of truth; every mutation
  persists immediately.
- Time/date/geometry logic belongs in `domain/` as pure functions with tests.
  Do not duplicate it in Composables (this caused the old Week/ring bugs).
- Inject `Clock` instead of calling `System.currentTimeMillis()` in logic.
- Global dialogs go through `FeedbackState` (`notify` / `askConfirm`).
- Changing persisted/backup shape: bump `AppInfo.SCHEMA_VERSION`, add migration
  in `StoreSchema`/`BackupCodec`, keep old keys readable, add tests.

## Layout

- `core/` — Clock, Dates
- `domain/` — RecordQueries, RecordTimeInput, EventTimeInput, RingSegments,
  WeekLayout, AppVersion
- `data/local/` — KeyValueStore, *Codec, StoreKeys, StoreSchema
- `data/repository/` — Label, Record, Schedule, Habit, Usage (with OpResult)
- `data/service/` — BackupManager, ScheduleService, UsageCollector
- `di/` — AppContainer, AppViewModelFactory
- `ui/time`, `ui/week`, `ui/habits`, `ui/usage`, `ui/settings` — one ViewModel + Screen each
- `ui/quickadd` — lock-screen quick-add Activity/Screen/ViewModel
- `ui/components/` — shared controls, FeedbackHost, PaletteGrid
- `data/platform/` — notifications, quick-add launcher, boot receiver, alarms, usage stats

## Data notes

- Week events persist with historical keys `mainName`/`mainColor`/`subName`;
  the Kotlin model uses `categoryName`/`categoryColor`/`title`.
- Daily completion dates are canonical padded `yyyy-MM-dd`; legacy unpadded
  keys are normalized on read. Schema 5 adds `completionTimes`
  (`date -> epoch millis`); legacy dates may be completed without a time.
- An intentionally empty label list must stay empty (key presence matters).
- Schedule import/export formats, examples and a generator:
  `docs/SCHEDULE_FORMAT.md`.
- Lock-screen quick add: notification action → `QuickAddLaunchReceiver`
  (broadcast) → `QuickAddActivity` with `showWhenLocked`. The activity PendingIntent
  form would trigger the PIN bouncer on secure lock screens. Enabling also
  requires `SYSTEM_ALERT_WINDOW` (the BAL exemption); no overlay bubble is drawn.
- Screen-time history lives under `usageDays` (schema 7). It is read from
  Android's `UsageStatsManager` with the special `PACKAGE_USAGE_STATS` grant and
  stored locally by `UsageRepository`. Raw events are only retained by Android
  for a limited time, so the Apps tab refreshes the last 7 days and a daily
  alarm snapshots the last 3 days; the repository never shrinks a stored day.

## Style

- No new third-party libraries without asking; keep the dependency surface small.
- Prefer small files and explicit names over shared mutable god-objects.
- Add a regression test in `app/src/test` for every bug fix.
