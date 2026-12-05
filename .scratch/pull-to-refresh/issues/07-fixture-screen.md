---
status: ready-for-agent
blocked_by: [3]
---

# 07: Fixture screen

## What to build

The Fixture screen gets pull to refresh on Android and iOS, following the pattern tickets 02 and 03 proved. A result or lineup XTTV has just posted should show up on a pull. A pull uses forced reads for the data the screen shows (add the force parameter to the UseCases and wrappers it needs), keeps the content on screen with the native spinner, and ends the spinner on success and on failure. Sections never loaded stay unloaded. A short screen is still pullable, and a pull while loading, in the error state or mid-Refresh does nothing. A failed pull shows "No internet connection" or "Couldn't refresh" through the shared snackbar, never both, and tracks `pull_to_refresh` with this screen's name and the result.

## Acceptance criteria

- [ ] A pull on Android and on iOS refreshes: the Fixture and its lineups
- [ ] The content stays on screen during a Refresh and the spinner ends on success and on failure
- [ ] A short screen is still pullable; a pull while loading, in the error state or mid-Refresh does nothing
- [ ] A failed pull keeps the content and shows exactly one correct snackbar
- [ ] The screen's name is added to the analytics screen list and the event is tracked on both platforms
- [ ] ViewModel tests on both platforms cover the behaviour above
- [ ] `scripts/check-conventions.sh`, `./gradlew check` and the iOS build pass
