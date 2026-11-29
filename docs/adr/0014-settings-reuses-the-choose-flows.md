# ADR-0014: Settings reuses the choose flows for My Player and My Club

**Status:** Accepted
**Date:** 2026-11-29
**Deciders:** Stefan Irndorfer

## Context
[ADR-0012](0012-settings-as-a-pushed-destination.md) kept the My Player and My Club pickers inside the Settings
screen. Home's first-time choice already had its own flow: a pushed Players search for My Player and an Association →
Club search for My Club. The Settings picker was a second implementation with a different drill-down (Association, League,
Player), a different club search and a marker on the current choice, so "Change" in Settings did not behave like the
first choice, and every fix to one flow had to be repeated in the other, on both platforms.

## Decision
We will make "Choose" and "Change" in Settings push the same choose screens Home pushes (`ChoosePlayerDestination` and
`ChooseClubDestination` on Android, `ChooseHeroDestination` on iOS). Choosing pops back to Settings, which shows the new
My Player or My Club. The Settings-hosted picker, its drill-down state and its back handling are removed on both platforms.
The destinations carry `fromSettings` so that `my_player_selected` and `my_club_selected` keep reporting `source = settings`.

## Options Considered

### Option A: Push the existing choose screens — chosen
| Dimension        | Assessment |
|------------------|------------|
| Complexity       | Low: one navigation call per button; deletes the duplicate |
| Cost             | A `fromSettings` flag on two destinations |
| Scalability      | A future change to the choose flow applies to both entry points |
| Team familiarity | High: same pattern as every pushed screen |

**Pros:** identical flow and UX from both entry points; less code to keep in step.
**Cons:** the current choice is no longer marked in the picker; Settings is covered by another screen while choosing.

### Option B: Keep the Settings picker and align it with the choose flows
**Pros:** no navigation change. **Cons:** two implementations stay, and they drift again.

## Trade-off Analysis
The marker on the current choice was the only thing the Settings picker offered that the first-time flow lacks. The user
asked for the same flow in both places, so it is dropped.

## Consequences
- Supersedes the part of ADR-0012 that kept the pickers inside Settings. The rest of ADR-0012 stands.
- Settings no longer needs a `BackHandler` for picker steps; the shell chevron's back-dispatcher route has no other user yet
  but stays, as ADR-0012 anticipates a second screen with internal back steps.
- The Settings view models no longer depend on club or Player listing use cases.
