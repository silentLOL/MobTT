---
status: resolved
blocked_by: [4]
---

# 06: Home, Licenses and directory pickers

## What to build

Home (replacing its `isLoading` flag with a skeleton of its cards), the Licenses list and the directory pickers (Association, Club, Player drill-down) show skeletons instead of spinners and raise the no-connection snackbar where they load over the network, on both platforms, following the pattern of ticket 04. Licenses reads local data, so it gets a skeleton but no snackbar.

## Acceptance criteria

- [x] Home, Licenses and the pickers show skeletons while loading, on both platforms
- [x] Home and the pickers raise one snackbar on no-connection; other failures stay inline-only (Android in full; iOS for Home's selection and Favorites and for the Players sheets; the iOS Home picker is ticket 09 and the Club screen's picker is ticket 07)
- [x] `no_connection_shown` is sent with `screen`
- [x] ViewModel tests on both platforms cover the behaviour; previews cover each skeleton

## Comments

- 2026-11-29: Android is complete: Home (selection, favorites, the favorite picker's Club search and Player drill-down), the Association and Club sheet of the Players and Choose Club screens, and Licenses. Home and the pickers have no retry of their own, so their snackbar has no Retry action; the Players and Choose Club sheets show an empty list on failure, as before. The Club screen's own picker stays for ticket 07, which changes `ClubViewModel`: pass `onNoConnection` to its `AssociationClubPicker`.
- 2026-11-29: iOS is partial: skeletons everywhere in scope, and the snackbar for Home's selection and Favorites and for the Players Association and Club sheets (its Retry is the sheet's retry). Not done on iOS: the Home favorite picker's Club search and Player drill-down read through `try?` and cannot tell no connection from any other failure. Doing it needs `KoinHelper` wrappers (`searchClubs`, `listLeagues`, `listLeaguePlayers` returning `DataResult`) and `PlayerDrillDownLoaders` returning results; worth its own ticket.

