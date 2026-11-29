---
status: resolved
blocked_by: []
---

# 10: A failure inside a picker sheet is not seen, and its skeleton is mislabeled

## What to build

Two findings from the manual check in ticket 08.

1. **The no-connection snackbar is hidden behind the picker sheet.** When the Association, Club or favorite picker is open and its list cannot load because there is no internet connection, the snackbar is raised, but a modal bottom sheet is drawn over the scaffold's snackbar host, so the user sees only an empty list ("No matches") and the snackbar has usually gone by the time the sheet is closed. Seen on the Android emulator (Players tab, Association sheet, airplane mode); iOS sheets are presented the same way and need the same check. The user should be told inside the sheet, or the snackbar must be shown above the sheet, and an empty list from a failed load should not read as "No matches".
2. **The sheet skeleton announces "Loading Player".** The Android directory skeleton reuses the Player screen's loading string, so a screen reader reads "Loading Player" for an Association or Club list. Give the picker sheets a loading label that fits them, in every shipped language on both platforms (iOS reuses the Club label for both sheets).

## Acceptance criteria

- [x] On both platforms, a picker sheet that cannot load because of no connection shows that in the sheet (and keeps the snackbar behaviour for the rest of the app)
- [x] An empty list caused by a failed load is not shown as "No matches"
- [x] The picker sheets' skeleton has a label that names what is loading, in every shipped language
- [x] ViewModel or view tests cover the sheet failure state; previews cover it

## Comments

- 2026-11-29: A picker list that cannot load now says why inside the sheet ("No internet connection" or "This list can't be loaded right now.") instead of "No matches": the Android Association and Club sheet and Home's favorite picker (Clubs and the Player drill-down), and iOS Home's favorite picker. The iOS Players sheets already showed their own error state with a retry. The no-connection snackbar is still raised and is still hidden while a modal sheet is open; the in-sheet message is what the user sees. The sheet and Players list skeletons now announce "Loading Associations", "Loading Clubs" and "Loading Players" (four new strings in every shipped language on both platforms). Checked on the Android emulator offline. These strings are not in Loco yet: a `loco.sh pull` replaces the Android files and drops them, so push them first.

