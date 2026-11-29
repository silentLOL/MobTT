---
status: resolved
blocked_by: []
---

# 01: Say so when a Club has no Teams in XTTV

Implement the spec in `../spec.md`: the Club Players use case reports a Club without Teams as a distinct result, and the Players list on Android and iOS shows "XTTV lists no Teams or Players for this Club" with a hint to try a similarly named Club in the same Association.

## Acceptance

- [x] A Club whose XTTV Team list is empty yields the "no Teams" result; a Club with Teams but no lineup Players does not
- [x] A failed XTTV request still shows "Players unavailable", never "no Teams"
- [x] Android Players list shows the empty state; strings localised
- [x] iOS Players list shows the same empty state; strings in the `.xcstrings`
- [x] Domain use case test, Android ViewModel test and an XTTV empty `team_list` sample are added
- [x] `./gradlew check` and the iOS tests pass (the check by hand on a device is Ticket 02)
