---
status: resolved
blocked_by: []
---

# 01: Android: Settings opens the choose screens

**What to build:** "Choose" or "Change" next to My Player or My Club in Settings pushes the same choose screens Home pushes for the first choice, and returns to Settings after a choice. Settings holds no picker.

**Blocked by:** None (can start immediately)

- [x] "Choose" and "Change" for My Player and My Club open the existing choose destinations on the current tab's stack; choosing pops back to Settings, which shows the new choice
- [x] The choose destinations carry a `fromSettings` flag; `my_player_selected` and `my_club_selected` report `source = settings` from Settings and `home` otherwise
- [x] The Settings picker state, actions, views, previews, back handler and the three `settings_picker_*` strings (all languages) are deleted; shared directory code still used by Home stays
- [x] Settings, Players and Club view-model tests cover the open-choose events and the `settings` source
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: Done on `develop`, not committed yet. `./gradlew check` passes. Not yet tried in the running app; ticket 03 covers that.
