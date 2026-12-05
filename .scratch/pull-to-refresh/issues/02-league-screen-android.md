---
status: ready-for-agent
blocked_by: [1]
---

# 02: League screen on Android: pull to refresh

## What to build

On the Android League screen the fan pulls the content down and the screen refreshes without leaving its content state. The hero card, the League table and any Fixtures or Player ranking page already loaded are refreshed with forced reads; pages never opened stay unloaded. The native Android spinner shows while the Refresh runs, the old content stays until the new content replaces it, and the screen never goes back to its skeleton. The content area is pullable even when it is shorter than the screen. A pull is ignored while the screen is loading, showing its full-screen error, or already refreshing.

A failed pull keeps the content and ends the spinner. A no-connection failure shows the existing "No internet connection" snackbar once, raised from the thrown error and not from the stale-served report; any other failure shows a new "Couldn't refresh" snackbar. The new string is added in all seven languages. A new `pull_to_refresh` analytics event (screen, result `success` or `failure`, no user data) gets its catalog row first, then Android tracking, and each pull and failure is logged without URLs. Only a pull raises the new snackbar.

This slice proves the Android pattern the remaining screens follow.

## Acceptance criteria

- [ ] Pulling the League screen refreshes the header, the table and the already-loaded Fixtures and Ranking pages; unopened pages stay unloaded
- [ ] The screen keeps its content during a Refresh, shows only the native spinner, and the spinner ends on success and on failure
- [ ] A short League screen is still pullable
- [ ] A pull while loading, in the error state or mid-Refresh does nothing
- [ ] A no-connection failure shows "No internet connection" exactly once; another failure shows "Couldn't refresh"; the content is unchanged after either
- [ ] "Couldn't refresh" exists in all seven Android languages
- [ ] The `pull_to_refresh` row is in the analytics catalog and the event is tracked with the right screen and result
- [ ] The League-detail ViewModel tests cover each behaviour above with fake use cases
- [ ] `scripts/check-conventions.sh` and `./gradlew check` pass
