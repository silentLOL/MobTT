---
status: ready-for-agent
blocked_by: [3]
---

# 06: Player screen

## What to build

The Player screen gets pull to refresh on Android and iOS, following the pattern tickets 02 and 03 proved. The Player and the sections already opened (Club, Teams, Rating history) refresh together; the rating history comes from its own source, so check whether it needs the same forced read. A pull uses forced reads for the data the screen shows (add the force parameter to the UseCases and wrappers it needs), keeps the content on screen with the native spinner, and ends the spinner on success and on failure. Sections never loaded stay unloaded. A short screen is still pullable, and a pull while loading, in the error state or mid-Refresh does nothing. A failed pull shows "No internet connection" or "Couldn't refresh" through the shared snackbar, never both, and tracks `pull_to_refresh` with this screen's name and the result.

## Acceptance criteria

- [ ] A pull on Android and on iOS refreshes: the Player and the already-loaded sections
- [ ] The content stays on screen during a Refresh and the spinner ends on success and on failure
- [ ] A short screen is still pullable; a pull while loading, in the error state or mid-Refresh does nothing
- [ ] A failed pull keeps the content and shows exactly one correct snackbar
- [ ] The screen's name is added to the analytics screen list and the event is tracked on both platforms
- [ ] ViewModel tests on both platforms cover the behaviour above
- [ ] `scripts/check-conventions.sh`, `./gradlew check` and the iOS build pass
