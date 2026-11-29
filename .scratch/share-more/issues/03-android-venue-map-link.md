---
status: ready-for-agent
blocked_by: [1]
---

# 03: Android: a map link in the shared text of a Scheduled Fixture

**What to build:** the shared text of a Scheduled Fixture gets one extra line after the address: a maps web link built from the same search text the Fixture screen's directions use (Venue name first, then every address part, joined with ", "). Finished Fixtures get no line, and neither does a Fixture with no Venue name and no address part. The shortened caption used with the image keeps the line for a Scheduled Fixture. See the spec's "Venue map link".

**Blocked by:** 01

- [ ] Scheduled share text ends its location lines with the map link on its own line, in English and German tests (full address, name only, city only, none)
- [ ] A Finished Fixture's text has no map link
- [ ] The shortened caption with the image keeps the map link for a Scheduled Fixture and omits it for a Finished one
- [ ] The link searches the same text as the Fixture screen's directions (one shared function, not a copy)
- [ ] The venue-directions spec's out-of-scope line about a maps link in the share is updated with a pointer to this feature
- [ ] `./gradlew check` passes
