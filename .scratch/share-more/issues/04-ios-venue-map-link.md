---
status: ready-for-agent
blocked_by: [2]
---

# 04: iOS: a map link in the shared text of a Scheduled Fixture

**What to build:** the same as ticket 03 on iOS: the Scheduled Fixture's share text and shortened caption get the maps link line, built from the same search text as the Fixture screen's directions.

**Blocked by:** 02

- [ ] Scheduled share text and caption carry the map link on its own line; tests cover full address, name only, city only, none, in English and German
- [ ] A Finished Fixture's text and caption have no map link
- [ ] The link searches the same text as the Fixture screen's directions (one shared function)
- [ ] iOS build and tests pass (`docs/DEVELOPMENT.md`)
