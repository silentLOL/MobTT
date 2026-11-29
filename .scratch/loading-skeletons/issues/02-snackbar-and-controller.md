---
status: ready-for-agent
blocked_by: []
---

# 02: Snackbar and controller

## What to build

A reusable `BatSnackbar` design-system component on both platforms: a message, an optional action and a variant (`Error`, `Info`), with identical token names. `BatToast` is untouched. An app-scoped `SnackbarController` (a Koin `single` on Android, an injected `@Observable` on iOS) holds a message queue, deduplicates identical consecutive messages and is called from ViewModels with one line. The shell renders it through a host above the bottom navigation (a Material snackbar host on Android, a SwiftUI overlay modifier on iOS). It auto-dismisses, a little longer when there is an action, and announces to TalkBack and VoiceOver. Strings "No internet connection" and "Retry" (reuse it if it exists) are added in every shipped language on both platforms. The `no_connection_shown` event with a `screen` parameter is catalogued in `docs/ANALYTICS.md` first and added to both platforms' analytics events. One ADR records the app-scoped controller.

## Acceptance criteria

- [ ] `BatSnackbar` renders on both platforms with message, optional action and both variants, with loading-state-style previews per CODING_STANDARDS §10
- [ ] The shell hosts it above the bottom navigation on both platforms
- [ ] The controller deduplicates identical consecutive messages and keeps queue order, with a unit test
- [ ] The snackbar auto-dismisses and is announced by TalkBack and VoiceOver
- [ ] Both strings exist in all shipped languages on both platforms
- [ ] `no_connection_shown` is catalogued before use and `scripts/check-conventions.sh` passes
- [ ] The ADR is added under `docs/adr/` from the template
- [ ] A debug trigger or preview shows the snackbar on both platforms
