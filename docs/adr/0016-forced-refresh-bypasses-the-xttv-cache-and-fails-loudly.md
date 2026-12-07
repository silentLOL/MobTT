# ADR-0016: A forced refresh bypasses the XTTV cache and fails loudly

**Status:** Accepted
**Date:** 2026-12-05
**Deciders:** Stefan Irndorfer

## Context
Every read from XTTV goes through `XttvApi`, which caches by URL (Clubs and Teams about an hour, Fixtures and standings
about five minutes) and, when a refresh fails, serves the stale entry and leaves XTTV alone for up to a minute
(ADR-0007). That is right for a screen that opens by itself, but a fan who pulls a screen down to **Refresh** it is
asking for newer data now. A plain read inside the cache window returns the same entry, and a failed read is hidden
behind stale data, so the screen could neither fetch fresh data nor say that the pull failed.

## Decision
We will give the use cases, the repository methods and `XttvApi.get` a default-off `forceRefresh` parameter. A forced
read skips the freshness check and the pause after a failure, shares a request already in flight, and on success
replaces the entry with the normal lifetime. When it fails it throws `NoConnection` (offline) or `DataUnavailable`,
never serves the stale entry, and leaves the entry and its freshness untouched. Passive reads are unchanged. The screen
keeps its content during a Refresh and shows only the platform's own spinner through an "is refreshing" flag, so a
Refresh does not go through the loading skeleton that Retry uses.

Only data that can have changed is forced: standings, Fixtures and the Player ranking. The League itself comes from the
cached directory of Associations and Leagues, which rarely changes and would cost one request per Association to
re-read.

## Options Considered

### Option A: A `forceRefresh` parameter down the layers — chosen
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Low: one defaulted parameter per layer, existing callers unchanged |
| Cost             | A few signatures, the iOS wrappers and the test fakes |
| Scalability      | Each screen's ticket adds the parameter to the use cases it reads |
| Team familiarity | Same style as the other explicit parameters in the use cases |

**Pros:** URL knowledge stays in `:core:xttv`; the force is visible at every call site; the default keeps passive reads as they are.
**Cons:** the parameter appears in several signatures, and every `PlayerRepository`, `LeagueRepository` and `FixtureRepository` fake had to accept it.

### Option B: Invalidate the cache, then re-run the normal read
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Med: a ViewModel would have to know which URLs a screen reads |
| Cost             | An invalidation API and a second call at every Refresh |
| Scalability      | Poor: every new endpoint widens what a ViewModel must list |
| Team familiarity | Unfamiliar in this codebase |

**Pros:** no parameter in the signatures.
**Cons:** leaks URL knowledge upward, and a failed read after the invalidation would have lost the stale entry.

## Trade-off Analysis
Both options bypass the TTL. Option B puts the cache's addresses in presentation code and can lose data on failure;
option A keeps both in the data layer. Throwing from a forced read instead of serving stale gives the screen a real
failure signal for the "No internet connection" and "Couldn't refresh" snackbars; the offline report that passive reads
raise (ADR-0015) is not used for a pull, so the message is never shown twice.

## Consequences
- A pull gets fresh data or an honest failure, and a failed pull costs nothing: the old content and cache entry stay.
- Passive reads still hide failures behind stale data, so a screen can only say a pull failed, not that it is out of date.
- Each screen that gains a pull adds `forceRefresh` to the use cases it reads and checks that no cache outside `XttvApi` (such as the Ratings Central histories) also needs it.
- Revisit if a forced read ever needs to refresh the League directory: that would need a cheaper way to find a League's Association than scanning each list.
