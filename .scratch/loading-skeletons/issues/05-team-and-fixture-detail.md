---
status: resolved
blocked_by: [4]
---

# 05: Team and Fixture detail

## What to build

The Team and Fixture screens show skeletons instead of spinners and raise the no-connection snackbar, on both platforms, following the pattern ticket 04 set (skeleton per screen and section, one snackbar per screen, inline state kept on an initial failure, content kept on a failed refresh, Retry reuses the inline retry, `no_connection_shown` with `screen`).

## Acceptance criteria

- [x] Team and Fixture screens and their sections show skeletons while loading, on both platforms
- [x] No-connection raises one snackbar; other failures stay inline-only
- [x] `no_connection_shown` is sent with `screen`
- [x] ViewModel tests on both platforms cover the behaviour; previews cover each skeleton

## Comments

- 2026-11-29: Both screens load once and show the error state on failure, so a no-connection failure shows the inline error plus the snackbar; a retry goes back through the skeleton, so "content kept on a failed refresh" holds trivially here. The Team screen's favorite flow and the Fixture screen's share and venue actions are unchanged. Not done (see ticket 04): a stale-cache entry masking a no-connection failure raises no snackbar.

