---
status: resolved
blocked_by: []
---

# 02: Snackbar and controller

## What to build

A reusable `BatSnackbar` design-system component on both platforms: a message, an optional action and a variant (`Error`, `Info`), with identical token names. `BatToast` is untouched. An app-scoped `SnackbarController` (a Koin `single` on Android, an injected `@Observable` on iOS) holds a message queue, deduplicates identical consecutive messages and is called from ViewModels with one line. The shell renders it through a host above the bottom navigation (a Material snackbar host on Android, a SwiftUI overlay modifier on iOS). It auto-dismisses, a little longer when there is an action, and announces to TalkBack and VoiceOver. Strings "No internet connection" and "Retry" (reuse it if it exists) are added in every shipped language on both platforms. The `no_connection_shown` event with a `screen` parameter is catalogued in `docs/ANALYTICS.md` first and added to both platforms' analytics events. One ADR records the app-scoped controller.

## Acceptance criteria

- [x] `BatSnackbar` renders on both platforms with message, optional action and both variants, with loading-state-style previews per CODING_STANDARDS §10
- [x] The shell hosts it above the bottom navigation on both platforms
- [x] The controller deduplicates identical consecutive messages and keeps queue order, with a unit test
- [x] The snackbar auto-dismisses and is announced by TalkBack and VoiceOver
- [x] Both strings exist in all shipped languages on both platforms
- [x] `no_connection_shown` is catalogued before use and `scripts/check-conventions.sh` passes
- [x] The ADR is added under `docs/adr/` from the template
- [x] A debug trigger or preview shows the snackbar on both platforms

## Comments

- 2026-11-29: `SnackbarController.show` and the `noConnectionShown` helpers have no callers yet; the screen tickets (04 to 07) own them. The iOS host lifts the snackbar by a fixed 64 pt to clear the tab bar, checked on an iPhone simulator only (not iPad or large Dynamic Type); ticket 08 re-checks it. The TalkBack and VoiceOver announcements are written but not heard on a device: ticket 08. Android placement comes from the scaffold's snackbar slot and was checked through previews, not on the emulator.
