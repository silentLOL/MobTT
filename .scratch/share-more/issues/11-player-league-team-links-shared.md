---
status: resolved
blocked_by: []
---

# 11: Shared Kotlin: Player, League and Team links

**What to build:** the Fixture link piece in the club domain also builds and reads `/p/<id>`, `/l/<id>` and `/t/<id>` links on the same links host from `AppConfig`, with the same rules. `linksHost` stays null until the domain is named, so no link is produced yet. See the spec's "Links for Player, League and Team".

- [x] Ids to URLs and back for each of the three kinds; another host, an unhandled reserved prefix, a missing or empty id, extra segments and a non-https URL read as not a link of that kind (`commonTest`)
- [x] With `linksHost` null every builder returns no link and every reader returns nothing
- [x] `GLOSSARY.md` Sharing section gains a short definition for these links, avoid-list as for Fixture link
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: `FixtureLinks` gained `playerLinkTo`/`leagueLinkTo`/`teamLinkTo` and `playerIdOf`/`leagueIdOf`/`teamIdOf` beside the Fixture ones, one regex per prefix compiled once; the class keeps its name (a rename to something like `SharedLinks` would be a wide refactor, left for later). The tests also feed the reserved `/c/` and an unknown `/x/` to every reader. `String.format` is not in common Kotlin, so the tests use a small `forKind` helper.
- 2026-11-29: Review: the unused-for-now readers are the ticket's own requirement (tickets 12 and 13 use them).
