---
status: ready-for-agent
blocked_by: [6]
---

# 09: iOS Home picker reports no connection

## What to build

On iOS, Home's favorite picker (the Club search and the Player drill-down) raises the no-connection snackbar when it cannot load because the device has no internet connection, as it already does on Android. Today those reads go through `try?` and cannot tell no connection from any other failure. Add `DataResult`-returning wrappers in `KoinHelper` for the three reads (`searchClubs`, `listLeagues`, `listLeaguePlayers`), make the picker's loaders return those results, and report through the existing snackbar controller with `no_connection_shown` and `screen` `home`. The Home snackbar has no Retry action, as on Android.

## Acceptance criteria

- [ ] `KoinHelper` has `DataResult` wrappers for the Club search, the Leagues of an Association and the Players of a League
- [ ] A no-connection failure while the picker searches Clubs or browses Players raises one snackbar and sends `no_connection_shown` once
- [ ] Any other failure stays an empty list with no snackbar
- [ ] `PlayerDrillDownLoaders` and the Home view model tests are updated and cover both cases
- [ ] `scripts/ios-build.sh` and `scripts/ios-test.sh` pass
