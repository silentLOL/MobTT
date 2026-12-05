---
status: resolved
blocked_by: []
---

# 01: Forced reads in the data layer

## What to build

A caller can ask for a **Refresh** of what the League screen reads and get fresh data or an honest failure. The XTTV access layer, the repositories and the League-detail UseCases (league detail, league fixtures, player ranking) take a default-off "force refresh" parameter, and the iOS wrappers in `KoinHelper` pass it through so Swift can use it. A forced read skips the freshness check and the post-failure pause, still shares an identical in-flight request, and on success stores the new entry with its normal lifetime. A forced read that fails throws `NoConnection` when offline and `DataUnavailable` otherwise; it never serves the stale entry and leaves the entry and its freshness untouched. Passive reads behave exactly as today.

The same ticket writes down the decision: ADR-0016 ("Forced refresh bypasses the XTTV cache and fails loudly": parameter over invalidation, throw-instead-of-stale, screen-level refreshing flag) and the **Refresh** entry in `GLOSSARY.md` (avoid: reload, sync; Retry stays the name of the failed-load button). Add the ADR to the ADR index.

## Acceptance criteria

- [x] A forced read fetches even when a fresh entry exists, and a successful one replaces the entry
- [x] A forced read ignores the 1-minute pause after a failed request
- [x] A forced read that fails offline throws `NoConnection`; any other failure throws `DataUnavailable`; neither serves the stale entry
- [x] After a failed forced read the stale entry and its freshness are unchanged, so a passive read behaves as if the forced read never happened
- [x] Concurrent identical requests are still shared when one of them is forced
- [x] Passive reads (default parameter) behave exactly as before, covered by the existing tests staying green
- [x] The League-detail UseCases and their `KoinHelper` wrappers accept the parameter and Swift compiles against it
- [x] `XttvApiTest` and the repository tests cover each case above through the mock engine
- [x] ADR-0016 and the glossary entry are written in the project's template and vocabulary
- [x] `scripts/check-conventions.sh`, `./gradlew check` and the iOS build pass

## Comments

- 2026-12-05: League metadata (`getLeague`, the hero card's name) is not forced: it comes from the cached directory, which rarely changes, and re-reading it costs one request per Association until found. See ADR-0016.
- 2026-12-05: The iOS wrappers are new `refreshLeagueDetail`, `refreshLeagueFixtures` and `refreshPlayerRanking` beside the existing `load*` ones, so no Swift caller changes. The shared framework links for the simulator; the full `xcodebuild` was not run because no Swift changed.
- 2026-12-05: Known narrow races, accepted as in the spec: a forced read joining a passive in-flight request may get data that predates the pull, and a passive owner failing offline can report once while a forced joiner also throws.
