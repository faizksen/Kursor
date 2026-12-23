# Kursor

An offline-first currency rate watcher for Android, written in Kotlin Multiplatform with a
Compose Multiplatform UI. It opens with the last known rates immediately — no spinner, no
waiting for the network — and refreshes them in the background.

| Watchlist | Pair with history | Converter |
| --- | --- | --- |
| ![Watchlist](docs/screenshots/watchlist.png) | ![Pair detail](docs/screenshots/pair.png) | ![Converter](docs/screenshots/converter.png) |

| Alerts | Settings | Sync log |
| --- | --- | --- |
| ![Alerts](docs/screenshots/alerts.png) | ![Settings](docs/screenshots/settings.png) | ![Sync log](docs/screenshots/sync-log.png) |

<img src="docs/screenshots/widget.png" width="360" alt="Home screen widget">

The app is a pet project built around one theme: **background work as the backbone of a
data layer**, not as a decoration. A home screen widget and threshold alerts have to work
while the app is closed and its process is dead — exactly where a coroutine in a
`ViewModel` does not reach and a foreground service is too much. `AlarmManager` is not an
option either: exact alarms need `SCHEDULE_EXACT_ALARM`, denied by default since Android
14, and its auto-granted twin `USE_EXACT_ALARM` is reserved for alarm clocks and calendars,
which a rate watcher is not. Inexact alarms know nothing about network constraints and do
not survive a reboot. WorkManager does both, so it holds the whole refresh path.

## What it does

- **A watchlist** of currency pairs, each with its own rate provider. Rates come from
  [Frankfurter](https://frankfurter.dev), which publishes the rates of 14 central banks and
  monetary authorities, so EUR/PLN can follow the Polish central bank while EUR/RUB follows
  the Russian one.
- **History and a chart** per pair over 30 days, 90 days or a year, with the extremes and
  the change over the period. Touching the chart puts a scrub line under the finger and
  shows the rate on that date; dragging moves it. Gaps longer than a day are drawn dashed,
  because a central bank that publishes on working days only has no rate for a Sunday and a
  solid line would invent one.
- **A converter** between any two currencies in the catalogue. When no provider quotes the
  pair directly, the rate is crossed through the chosen base currency, and the card says so.
- **Threshold alerts**: notify when a pair goes above or below a value, once or every time.
  Checked after every refresh, while the app is closed.
- **A home screen widget** with the watched pairs and their daily change, refreshed
  whenever the data or the watchlist changes.
- **Settings**: base currency, refresh interval, Wi-Fi only, how much history to keep,
  theme, and clearing the rate cache.

## Architecture

The database is the single source of truth. The UI never waits for a request: the network
writes into Room, and screens observe Room through `Flow`.

```
feature:watchlist  feature:pairdetail  feature:converter  feature:alerts  feature:settings
                                   │
                        core:ui · core:designsystem
                                   │
                              core:domain          ← use cases, SyncScheduler interface
                                   │
                              core:data            ← repositories, error classification
                            ╱             ╲
                  core:database        core:network
                   (Room, KMP)        (Ktor, KMP)
                                   │
                               core:model
```

`core:sync` sits beside the domain layer and implements its `SyncScheduler` interface with
WorkManager. It is the only Android-only module in the chain, which is what keeps the
domain and data layers portable: on iOS the same use cases need a different scheduler, not
a different data layer.

| Module | What lives there |
| --- | --- |
| `app` | Android application, `Configuration.Provider`, activity |
| `composeApp` | Shared app shell: navigation host, theme, top-level destinations |
| `core:model` | Plain Kotlin types shared by every layer |
| `core:database` | Room entities, DAOs, migrations, exported schemas |
| `core:network` | Ktor client and remote DTOs |
| `core:data` | Repositories, mappers, error classification |
| `core:domain` | Use cases and the `SyncScheduler` interface |
| `core:datastore` | Settings, stored in DataStore Preferences |
| `core:sync` | Workers, scheduling policy, sync logging, notifications |
| `core:designsystem` | Colours, typography, dimensions, shared components |
| `core:ui` | MVI base classes, shared formatting and filters |
| `core:format` | Number and date formatting per platform |
| `feature:*` | One screen each, with its own view model and strings |
| `widget` | The Glance widget |

The strings the database stores are described by sealed hierarchies next to the entities,
so an unknown value read from an older database degrades instead of crashing.

## Background work

| Work | Trigger | Uniqueness | What it does |
| --- | --- | --- | --- |
| `FiatRatesSyncWorker` | periodic, interval from settings; one-off behind the refresh button; one-off per pair | unique per trigger | Fetches rates for the watched pairs, writes them and logs the run |
| `HistoryBackfillWorker` | a pair is added or its provider changes | unique, kept | Loads the history of that pair as deep as the settings ask |
| `AlertCheckWorker` | after every successful refresh | unique, replaced | Compares the new rates against the rules and posts notifications |

All of them retry with exponential backoff from 30 seconds and give up after three
attempts. The periodic work is rescheduled with `UPDATE` whenever the settings change, so
changing the interval does not leave a second schedule behind.

**Where the framework's limits show.** WorkManager survives a reboot and process death, but
not a force-stop: until the user opens the app again, nothing is scheduled. Doze defers
work beyond its own interval, so "every six hours" means "no more often than every six
hours", which is why the sync log records what actually ran and the UI reads freshness from
that log rather than from a timer. The periodic minimum is 15 minutes, below which the
interval is silently raised.

## How errors are handled

A failed request is not just a failure: whether it is worth retrying is a property of the
error, and it decides what WorkManager does next.

| Kind | Examples | Result |
| --- | --- | --- |
| Transient | no network, timeout, 5xx, 429 with `Retry-After` | `Result.retry()` until the attempt cap |
| Permanent | unknown currency, unparsable body, unknown provider | `Result.failure()`, written to the log |

Every run leaves one row in the sync log: provider, trigger, timings, result, error kind,
how many rates were updated, which attempt it was. The watchlist reads its freshness from
that log, so "updated 40 minutes ago" survives a restart, and a partial refresh can say so
instead of pretending everything is current.

## Testing

678 tests across 85 files, all on the JVM. Background work is tested without a device by
splitting it in two: the worker itself only translates a use case's outcome into a
`Result`, and everything it needs to decide is a plain function.

- **Scheduling policy** is tested by building the `WorkRequest` and asserting on its
  constraints: that Wi-Fi only becomes `NetworkType.UNMETERED`, that the interval follows
  the settings, that the battery constraint is set.
- **Use cases** are tested against fakes of the repositories, with a virtual clock, so
  "a rate older than a day" needs no waiting.
- **Room** is tested in-memory on the JVM through the bundled SQLite driver, migrations
  included — including that the log returns the last *successful* run rather than the last.
- **View models** are tested through their state flow with Turbine.

Two instrumentation tests remain, and only because they cannot be anything else: that the
dependency graph assembles on a real device, and that the worker factory can build every
worker.

## Startup

Cold start is measured with Macrobenchmark on a Pixel 6a (Android 16), ten iterations per
mode, median of time to initial display:

| How the app is compiled | Cold start | Against the interpreter |
| --- | --- | --- |
| None — bytecode interpreted, nothing precompiled | 400 ms | — |
| Baseline profile | **314 ms** | −22 % |
| Fully compiled ahead of time | 468 ms | +17 % |

The baseline profile is generated by driving the app through startup, all four tabs and a
pair's history, so the classes and methods of that path are compiled when the app is
installed instead of being interpreted on first run.

The third row is the interesting one: compiling *everything* ahead of time is slower than
compiling the startup path. More compiled code means a larger file to page in, and the
profile-guided layout that puts startup code together is lost. It is a useful reminder that
"more AOT" is not a synonym for "faster", and it is why `CompilationMode.Full()` is a
measurement here, not a shipping configuration.

```bash
./gradlew :app:generateBaselineProfile                       # regenerate, needs a device
./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest    # re-measure
```

The profile is committed at `app/src/main/generated/baselineProfiles/baseline-prof.txt`
and ships inside the APK, so a fresh install gets it without a network round trip.

## Build and test

```bash
./gradlew :app:assembleDebug              # development build
./gradlew :app:assembleStaging            # release build with R8, debug-signed, installs alongside
./gradlew :app:assembleRelease            # production build
./gradlew testAndroidHostTest testDebugUnitTest   # unit tests
./gradlew detekt                          # static analysis, ktlint rules included
./gradlew compileKotlinIosSimulatorArm64  # the shared code still compiles for iOS
```

Every push and pull request runs detekt, the tests and the Android build on Linux. The iOS
compilation needs macOS, because Kotlin/Native cannot produce iOS binaries anywhere else,
and macOS runners queue long enough to hold up a push, so it runs weekly and on demand
instead.

## Stack

Kotlin 2.4 · Coroutines + Flow · Compose Multiplatform 1.13 + Material 3 · Koin · Room 3
with the bundled SQLite driver · DataStore · WorkManager · Glance · Ktor +
kotlinx.serialization · Macrobenchmark + Baseline Profiles · Gradle version catalog with
convention plugins · detekt · `minSdk 28`, `compileSdk 37`

## What I would do differently

- **The database would store rates as integers from the start.** It began with `Double`,
  and the migration to scaled integers came later, after rounding had already shown up in
  a test. Money is not a floating-point quantity, and a chart over a year makes that
  visible.
- **The sync log would be designed before the first worker, not after the second.** The
  freshness row, the diagnostics screen and the alert history all read from it, and each of
  them pulled a new column into the table.
- **The scheduler interface would take a plan object immediately.** It started with a bare
  `schedulePeriodicSync()`, and every setting that could change the schedule — the interval,
  Wi-Fi, the battery — meant another parameter and another round of test updates.
- **The benchmark module would come before the README's architecture section.** Writing
  "fast because it is offline-first" is easy; 400 ms against 314 ms is a fact, and it took
  an afternoon to get rather than a paragraph.
- **iOS would get a running app earlier.** The shared code compiles for the simulator and
  has from the beginning, but without an app to launch, "it compiles" is the only thing
  anyone can say about it.
