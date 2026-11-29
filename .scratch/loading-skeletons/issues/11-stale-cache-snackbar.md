---
status: resolved
blocked_by: []
---

# 11: Say so when a refresh failed for no connection behind cached data

## What to build

`XttvApi` and `RatingsCentralHistories` serve a stale or held entry when a refresh fails, so no screen sees the failure. When that failure is a missing internet connection they now report it to a shared `NoConnectionReports` signal (domain), and the app shows one app-wide "No internet connection" snackbar, without a Retry (the screen shows data and has no in-place refresh). Android shows it from the shell (`showNoConnectionWhenReported`), iOS through a `KoinHelper` bridge and the same helper in the shell. The `no_connection_shown` event is sent once per snackbar with the new `screen` value `stale_data`, catalogued in `docs/ANALYTICS.md`. A server error behind a stale entry is not reported.

## Acceptance criteria

- [x] An offline refresh served from a stale entry reports once; a 5xx behind a stale entry, and an offline failure with nothing cached, report nothing (Ktor mock-engine tests for XTTV and Ratings Central)
- [x] The Android shell and the iOS shell show one snackbar without an action and send `no_connection_shown` with `stale_data` once; a repeat while it is up adds nothing (unit tests on both platforms)
- [x] `stale_data` is catalogued before use
- [x] `./gradlew check`, the iOS build and the iOS tests pass (checked on a tree of HEAD plus these changes)

## Comments

- 2026-11-29: Chosen over a per-screen snackbar with its own Retry: a stale entry means the screen shows data, there is nothing to retry in place, and a per-screen version needed every ViewModel to know whether its screen is on top. The signal is one app-scoped flow (`NoConnectionReports`, a Koin `single` in the club domain module) that drops a burst to one.
