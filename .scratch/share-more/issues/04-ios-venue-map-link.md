---
status: resolved
blocked_by: [2]
---

# 04: iOS: a map link in the shared text of a Scheduled Fixture

**What to build:** the same as ticket 03 on iOS: the Scheduled Fixture's share text and shortened caption get the maps link line, built from the same search text as the Fixture screen's directions.

**Blocked by:** 02

- [x] Scheduled share text and caption carry the map link on its own line; tests cover full address, name only, city only, none, in English and German
- [x] A Finished Fixture's text and caption have no map link
- [x] The link searches the same text as the Fixture screen's directions (one shared function)
- [x] iOS build and tests pass (`docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: The link is the same Google Maps URL as on Android (`MapsWeb.searchLink`, next to `venueSearchText`, which the Fixture screen's directions use), so a share reads the same from either platform and works for a recipient on Android; its percent-encoding keeps the characters Android's `Uri.encode` keeps. The in-app directions still open Apple Maps (`AppleMaps.search`). The expected links in `FixtureShareTests` are the same literals as in `FixtureShareTest` on Android. German is tested for a Scheduled Fixture with a full address; the other variants are English only.
- 2026-11-29: `ios-test.sh`: 263 tests passed.
- 2026-11-29: `theMapLinkEncodesCharactersThatWouldBreakAQuery` pins the encoding of `& # % +`, comma and space (264 tests passed). An empty-string Venue cannot reach the share: the XTTV mapper trims it and turns an empty value into null. The same encoding is not yet pinned on Android; a one-line test there would close that.
