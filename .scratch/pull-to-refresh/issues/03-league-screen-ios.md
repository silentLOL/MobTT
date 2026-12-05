---
status: ready-for-agent
blocked_by: [1, 2]
---

# 03: League screen on iOS: pull to refresh

## What to build

The iOS League screen behaves exactly as ticket 02 describes for Android: a standard pull refreshes the header, the League table and the already-loaded Fixtures and Ranking pages with forced reads, keeps the content on screen with the native spinner, and ends the spinner when the data lands or the fetch fails. The ViewModel exposes an async entry point that returns only when the Refresh finishes, so `.refreshable` ends at the right moment. The content is always scrollable so a short screen is still pullable. Failure feedback reuses the shared snackbar controller with the same two messages, and "Couldn't refresh" is added to the iOS string catalog in all seven languages. The `pull_to_refresh` event and logging follow the catalog row ticket 02 wrote.

This slice proves the iOS pattern the remaining screens follow.

## Acceptance criteria

- [ ] Pulling the League screen refreshes the header, the table and the already-loaded Fixtures and Ranking pages; unopened pages stay unloaded
- [ ] The content stays on screen during a Refresh and the spinner ends on success and on failure
- [ ] A short League screen is still pullable
- [ ] A pull while loading, in the error state or mid-Refresh does nothing
- [ ] A no-connection failure shows "No internet connection" exactly once; another failure shows "Couldn't refresh"; the content is unchanged after either
- [ ] "Couldn't refresh" exists in the iOS string catalog in all seven languages
- [ ] The event is tracked with the right screen and result
- [ ] The League-detail ViewModel tests cover each behaviour above
- [ ] The iOS build and its tests pass
