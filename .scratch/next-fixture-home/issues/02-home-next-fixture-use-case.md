---
status: ready-for-agent
blocked_by: [1]
---

# 02: One shared use case resolves a Next Fixture per Home card and Refresh reads them

## What to build

A shared use case in the user domain resolves the Next Fixture for one Home card, named by its Favorite: a Team's own, a Club's earliest across its Teams (with the Team name), a Player's Club's (with the Club name and Team name). It takes `forceRefresh`, throws when a read fails, and answers nothing for a card that can no longer be resolved. The Refresh of Home reads every card's Next Fixture with `forceRefresh` and returns them with the hero and Favorites, all or nothing. The iOS Koin helper exposes the lookup as a `DataResult` call and the refresh result carries the Next Fixtures. The old upcoming-Fixtures use case and result type are deleted. The analytics catalog row for `detail_opened` names Fixture.

## Acceptance criteria

- [ ] Team, Club (earliest across Teams, labelled with the Team name, free week when none), Player (Club's result with the Club name) and an unresolvable card are covered by use case tests with fake repositories
- [ ] `forceRefresh` reaches every read; one failing read fails the whole call; the Home Refresh test covers the Next Fixtures being returned and a failure keeping the call all-or-nothing
- [ ] The old upcoming-Fixtures use case, result type, test and Koin registration are deleted after a repo-wide grep shows no other user; the new use case is registered in the user domain module
- [ ] The Koin helper exposes the single-card lookup as a `DataResult` and the Home Refresh result includes the Next Fixtures; `docs/SKIE_BRIDGE.md` needs no change
- [ ] `docs/ANALYTICS.md` `detail_opened` row says it also covers a Fixture opened from Home
- [ ] `./gradlew ktlintFormat check`, the `:domain:user` tests on both targets and the shared-umbrella iOS framework link pass
