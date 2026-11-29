---
status: resolved
blocked_by: [1, 2]
---

# 03: Document the shared choose flow and check it on devices

**What to build:** The decision is recorded, and the flow is confirmed in the running apps on both platforms, since navigation wiring has no automated test.

**Blocked by:** 01, 02

- [x] ADR-0014 supersedes the picker part of ADR-0012; ADR-0012's status links to it and `docs/adr/README.md` lists it
- [x] `docs/ANALYTICS.md` says when `source = settings` applies
- [x] Android emulator: from Settings opened on each tab, "Choose" and "Change" open the Player and Club flows, choosing returns to Settings with the new value, and Back leaves without changing it
- [x] iOS simulator: the same, including the edge swipe back
- [x] Changing from My Player to My Club (and back) replaces the other choice
- [x] Next loco sync does not restore the deleted `settings_picker_*` keys

## Comments

- 2026-11-29: ADR-0014 and the analytics doc are written. The device checks are the only open work; the `run-mobtt` skill drives both platforms.
- 2026-11-29: Device checks done by the user on both platforms; all items pass.
