---
status: resolved
blocked_by: [1]
---

# 03: Android: a map link in the shared text of a Scheduled Fixture

**What to build:** the shared text of a Scheduled Fixture gets one extra line after the address: a maps web link built from the same search text the Fixture screen's directions use (Venue name first, then every address part, joined with ", "). Finished Fixtures get no line, and neither does a Fixture with no Venue name and no address part. The shortened caption used with the image keeps the line for a Scheduled Fixture. See the spec's "Venue map link".

**Blocked by:** 01

- [x] Scheduled share text ends its location lines with the map link on its own line, in English and German tests (full address, name only, city only, none)
- [x] A Finished Fixture's text has no map link
- [x] The shortened caption with the image keeps the map link for a Scheduled Fixture and omits it for a Finished one
- [x] The link searches the same text as the Fixture screen's directions (one shared function, not a copy)
- [x] The venue-directions spec's out-of-scope line about a maps link in the share is updated with a pointer to this feature
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: The link is `https://www.google.com/maps/search/?api=1&query=<search text>`, built by `mapsWebUrl` next to `venueSearchText`, which the Fixture screen's directions already use; the screen's browser fallback now calls the same `mapsWebUrl`. It is independent of `linksHost`: a Scheduled Fixture's text carries it even while there is no Fixture link. In the full text it follows the address line; in the caption it follows the kickoff, before the Fixture link.
- 2026-11-29: German is tested for a Scheduled Fixture with a full address; name only, city only and none are tested in English only, since the link builder does not depend on the language. The spec's optional ADR note is not needed: no messenger assumption was found to hold.
