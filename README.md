# Daily Exercise Tracker

Android app for tracking a daily exercise routine. Kotlin, Jetpack Compose (Material 3), Room, Hilt,
DataStore, WorkManager. Minimum Android version: 8.0 (API 26).

## Build and test

```
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug
./gradlew :app:testDebugUnitTest    # all tests; no device needed (Robolectric)
```

## Automatic builds

`.github/workflows/android.yml` runs the tests for every pull request and every push to `main`. Merging into the
`release` branch also builds the APK and publishes it under Releases. The repository secret
`DEBUG_KEYSTORE_BASE64` (`base64 -w0 ~/.android/debug.keystore`) keeps the signing key the same between
builds, so a new APK installs over the old one without losing data.

## Structure

```
domain/        models, repository interfaces, use cases (no Android or Room code)
data/          Room, DataStore, repository implementations, reminder worker
presentation/  one package per screen: UiState, events, ViewModel, composables
di/            Hilt modules
utils/         clock and calendar helpers
```

Screens send events to their ViewModel, which calls use cases. Changes come back through Room flows, so
the database is the only source of truth.

## How daily progress works

- Opening the app creates one row per active exercise for that day, starting at zero. A unique index on
  `(exerciseId, date)` guarantees a single record per day. Days on which the app was never opened have
  no record and show as "No workout recorded".
- Each row stores its own copy of the target, unit and active state. `DailyProgressSynchronizer` keeps
  today's rows in line with the exercise list; past rows are never updated.
- Deleting an exercise sets `isDeleted` instead of removing the row, so history stays complete. It also
  means an empty `exercises` table can only be a first launch, which is when defaults are inserted.
- Exercise photos are copied (reduced to 1024 px) into app storage; the database stores only the file name.
- Daily tasks (the to-do list) belong to one date and do not repeat; unfinished tasks stay on their day.
- The graphs in History plot that overall completion per day, or its monthly average for a year. Days without
  a record have no bar and are left out of averages.
- Overall completion is the average of each exercise's completion, because reps, seconds and minutes
  cannot be added together.
