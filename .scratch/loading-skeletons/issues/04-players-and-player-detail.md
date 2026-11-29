---
status: ready-for-agent
blocked_by: [1, 2, 3]
---

# 04: Players and Player detail

## What to build

The Players list, the Player screen and its sections (Club, Teams, Rating history) show skeletons shaped like their content instead of spinners, on both platforms. A no-connection failure shows the snackbar, both with content (a failed refresh or retry keeps the content) and without (the inline "Can't load" state stays and the snackbar joins it). Other failures stay inline-only. Several sections failing together produce one snackbar. The snackbar's Retry reuses the screen's existing retry. `no_connection_shown` is sent with the screen name. This is the first full vertical slice and sets the pattern the other screen tickets follow.

## Acceptance criteria

- [ ] Players list, Player header and each Player section show a skeleton while loading, on both platforms
- [ ] No-connection raises exactly one snackbar; a plain `DataUnavailable` raises none
- [ ] A failed retry with content on screen keeps the content
- [ ] Snackbar Retry triggers the same reload as the inline retry
- [ ] `no_connection_shown` is sent with `screen`
- [ ] ViewModel tests on both platforms cover the above; previews cover each skeleton

## Comments

- 2026-11-29: From ticket 01: add a channel so a no-connection failure that is masked by a stale cache entry still raises the snackbar, and check the domain use cases that catch `DataUnavailable` (`GetPlayerClubUseCase`, `ObserveMyTeamsUseCase`, `PlayerLineups`, `ListLeaguePlayersUseCase`) so they do not swallow `NoConnection`.
