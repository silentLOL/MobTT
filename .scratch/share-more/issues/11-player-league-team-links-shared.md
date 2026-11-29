---
status: ready-for-agent
blocked_by: []
---

# 11: Shared Kotlin: Player, League and Team links

**What to build:** the Fixture link piece in the club domain also builds and reads `/p/<id>`, `/l/<id>` and `/t/<id>` links on the same links host from `AppConfig`, with the same rules. `linksHost` stays null until the domain is named, so no link is produced yet. See the spec's "Links for Player, League and Team".

- [ ] Ids to URLs and back for each of the three kinds; another host, an unhandled reserved prefix, a missing or empty id, extra segments and a non-https URL read as not a link of that kind (`commonTest`)
- [ ] With `linksHost` null every builder returns no link and every reader returns nothing
- [ ] `GLOSSARY.md` Sharing section gains a short definition for these links, avoid-list as for Fixture link
- [ ] `./gradlew check` passes
