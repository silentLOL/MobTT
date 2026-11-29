---
status: resolved
blocked_by: []
---

# 02: iOS: Settings opens the choose screens

**What to build:** The same behaviour on iOS: "Choose" or "Change" in Settings pushes the choose flow Home uses, from whichever tab Settings was opened, and returns to Settings after a choice.

**Blocked by:** None (can start immediately)

- [x] "Choose" and "Change" push the choose destination onto the selected tab's stack; it is registered on the Home, League, Club and Players stacks
- [x] A choice made from Settings pops back to Settings; a first choice from Home or the League tab still returns to the tab's root
- [x] The Players view model takes an analytics source; Settings passes `settings`, the default stays `home`
- [x] The Settings picker state, actions, views, previews, back-swipe strip, VoiceOver escape and the three `settings_picker_*` strings are deleted
- [x] Settings and Players view-model tests cover the open-choose events and the `settings` source
- [x] `./scripts/ios-build.sh` and `./scripts/ios-test.sh` pass

## Comments

- 2026-11-29: Done on `develop`, not committed yet. Build and 214 tests pass. Not yet tried in the simulator; ticket 03 covers that.
