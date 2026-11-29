---
status: resolved
blocked_by: []
---

# 01: No-connection signal

## What to build

A load that fails because the device has no internet connection is recognisable as such, on both platforms, and a timeout or a server error is not. A new subtype of `DataUnavailable` marks it. `:core:xttv` and `:core:ratings-central` classify it from the Ktor failure (unresolved host, no route, connect or socket failure). A stale cache entry is still served on a no-connection failure (the signal for that case moves to ticket 04). On iOS `DataResult` gains a no-connection case, and every wrapper in `KoinHelper` that can raise it is updated. No-connection failures are logged below error level and produce no Crashlytics non-fatal.

## Acceptance criteria

- [x] A connect or unresolved-host failure yields the no-connection subtype; a timeout or a 5xx yields a plain `DataUnavailable`
- [x] A stale cache entry is still served on a no-connection failure
- [x] iOS `DataResult` has a no-connection case and Swift can match it with `onEnum(of:)`
- [x] No Crashlytics non-fatal is recorded for a no-connection failure
- [x] Ktor mock-engine tests cover each case in `:core:xttv` and `:core:ratings-central`
- [x] `scripts/check-conventions.sh` and `./gradlew check` pass

## Comments

- 2026-11-29: Stale-cache signal deferred to ticket 04: `XttvApi` and `RatingsCentralHistories` return the stale value without reporting the failure, so ticket 04 needs a channel from the data sources up to the ViewModels. Domain use cases that catch `DataUnavailable` (`GetPlayerClubUseCase`, `ObserveMyTeamsUseCase`, `PlayerLineups`, `ListLeaguePlayersUseCase`) also swallow `NoConnection`.
- 2026-11-29: The mock-engine tests inject the offline predicate; the real Android and iOS classification is tested in `:core:network` (`NoConnectionTest`).
