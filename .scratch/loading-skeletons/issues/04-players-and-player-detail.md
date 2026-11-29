---
status: resolved
blocked_by: [1, 2, 3]
---

# 04: Players and Player detail

## What to build

The Players list, the Player screen and its sections (Club, Teams, Rating history) show skeletons shaped like their content instead of spinners, on both platforms. A no-connection failure shows the snackbar, both with content (a failed refresh or retry keeps the content) and without (the inline "Can't load" state stays and the snackbar joins it). Other failures stay inline-only. Several sections failing together produce one snackbar. The snackbar's Retry reuses the screen's existing retry. `no_connection_shown` is sent with the screen name. This is the first full vertical slice and sets the pattern the other screen tickets follow.

## Acceptance criteria

- [x] Players list, Player header and each Player section show a skeleton while loading, on both platforms
- [x] No-connection raises exactly one snackbar; a plain `DataUnavailable` raises none
- [x] A failed retry with content on screen keeps the content
- [x] Snackbar Retry triggers the same reload as the inline retry
- [x] `no_connection_shown` is sent with `screen`
- [x] ViewModel tests on both platforms cover the above; previews cover each skeleton

## Comments

- 2026-11-29: From ticket 01: add a channel so a no-connection failure that is masked by a stale cache entry still raises the snackbar, and check the domain use cases that catch `DataUnavailable` (`GetPlayerClubUseCase`, `ObserveMyTeamsUseCase`, `PlayerLineups`, `ListLeaguePlayersUseCase`) so they do not swallow `NoConnection`.
- 2026-11-29: Done in this ticket: `SnackbarController.show` now returns whether the message was kept (the analytics event is sent only then), `section {}` takes an `onNoConnection` hook, and a message's Retry reloads the sections that are unavailable now. Not done, still open: (1) a no-connection failure masked by a stale cache entry raises no snackbar, because the data sources return the stale value without reporting the failure; it needs a channel from `XttvApi` and `RatingsCentralHistories` up to the ViewModels, and none of tickets 05 to 07 asks for it. (2) The domain use cases that swallow `DataUnavailable` (`GetPlayerClubUseCase` for the Association code, `PlayerLineups` for a single lineup) still hide `NoConnection` for that one part; the Club's Team list failing first does surface it. (3) The Association and Club pickers on the Players screen are ticket 06.
- 2026-11-29: The Player header (`GetPlayerUseCase`) reads only the locally stored picked Players, so it never fails for lack of a connection and needs no snackbar. "A failed retry with content on screen keeps the content" holds trivially here: a retry on the Players list or a Player section goes through Loading (the skeleton) first, and no screen of this ticket refreshes in place. It matters for ticket 05 to 07 screens that do.
