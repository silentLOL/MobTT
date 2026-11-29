---
status: ready-for-agent
blocked_by: [4]
---

# 07: Club and League

## What to build

The Club screen, the League tab and League detail (hero, standings, and the Fixtures and Player ranking pages) show skeletons instead of spinners and raise the no-connection snackbar, on both platforms, following the pattern of ticket 04. League detail's Fixtures and Player ranking pages already load on first open, so each page gets its own skeleton and a failure of one still produces a single snackbar for the screen.

**Gate outside the tracker:** the League detail files carry uncommitted work from the League detail tabs change. Do not start this ticket until that work is committed.

## Acceptance criteria

- [ ] Club, League tab and League detail (each page) show skeletons while loading, on both platforms
- [ ] No-connection raises one snackbar per screen; other failures stay inline-only
- [ ] The Club screen's Association and Club picker reports no connection (pass `onNoConnection` to its `AssociationClubPicker` on Android, the sheet loads on iOS)
- [ ] `no_connection_shown` is sent with `screen`
- [ ] The existing League detail ViewModel tests keep passing and cover the new behaviour on both platforms; previews cover each skeleton
