---
status: resolved
blocked_by: [4]
---

# 07: Club and League

## What to build

The Club screen, the League tab and League detail (hero, standings, and the Fixtures and Player ranking pages) show skeletons instead of spinners and raise the no-connection snackbar, on both platforms, following the pattern of ticket 04. League detail's Fixtures and Player ranking pages already load on first open, so each page gets its own skeleton and a failure of one still produces a single snackbar for the screen.

**Gate outside the tracker:** the League detail files carry uncommitted work from the League detail tabs change. Do not start this ticket until that work is committed.

## Acceptance criteria

- [x] Club, League tab and League detail (each page) show skeletons while loading, on both platforms
- [x] No-connection raises one snackbar per screen; other failures stay inline-only
- [x] The Club screen's Association and Club picker reports no connection (pass `onNoConnection` to its `AssociationClubPicker` on Android, the sheet loads on iOS)
- [x] `no_connection_shown` is sent with `screen`
- [x] The existing League detail ViewModel tests keep passing and cover the new behaviour on both platforms; previews cover each skeleton

## Comments

- 2026-11-29: `MyTeams` gained a `NoConnection` case (domain), because the use case turned every failure into `MyTeams.Unavailable` and hid the cause; the League tab maps it to its inline "Can't load" state and raises the snackbar. The Club screen's picker (Android) passes `onNoConnection` to the shared `AssociationClubPicker`; the iOS Club screen has no picker of its own, so nothing is left there. League detail's Fixtures and Ranking pages each have their own skeleton, and pages failing together give one snackbar whose Retry reloads the League and only the pages already opened. Not done (see ticket 04): a stale-cache entry masking a no-connection failure.

