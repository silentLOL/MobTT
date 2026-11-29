---
status: resolved
blocked_by: [1, 5, 7, 9, 11]
---

# 12: Android: open a Player, League or Team from a link

**What to build:** on Android the verified App Link filter covers `/p/`, `/l/` and `/t/`; an incoming link, cold start or running, leaves the back stack as Home with that screen on top, even before onboarding is done. The Rating history, League table and Team shares carry their link (text ends with it, QR code on the image). One opening event per kind is logged with cold start or already running (catalog row first). See the spec's links decisions and ticket 05 of Fixture sharing for the pattern.

**Blocked by:** 01, 05, 07, 09, 11

- [x] App Link intent filter covers the three new path prefixes; opening each lands on Home with that screen on top
- [x] Works before onboarding is done; a URL that isn't such a link changes nothing; an unknown id lands on the screen's existing error state
- [x] The three shares carry their link in text and QR code when `linksHost` is set, and none when it is null
- [x] Opening events `player_link_opened`, `league_link_opened`, `team_link_opened` logged with cold start or running (`BackStackGlobalNavigator` and shell ViewModel tests)
- [x] `./gradlew check` passes

## Comments

- 2026-11-29: The App Link filter in the manifest has `/p/`, `/l/` and `/t/` beside `/f/`. `FixtureLinkViewModel` tries the four kinds in turn and logs `player_link_opened`, `league_link_opened` or `team_link_opened` with cold or running start (catalog rows in `docs/ANALYTICS.md`); `MobTTApp` maps each to `navigateTo{Player,League,Team}FromLink`, which use `navigateFromStart` (Home, then the screen). Any other URL, including the reserved `/c/`, is ignored (tested).
- 2026-11-29: The Rating history, League table and Team ViewModels take `FixtureLinks` and put the link on the share event; the Screens pass it to `ShareImageCapture` (QR code) and the text builders (`endingWith`). With `linksHost` null the link is null, so the text and image are as before. Tests: ViewModel tests with and without a host, and a share-text test per builder.
- 2026-11-29: Not changed, deliberately: `navigateFromStart` already works for any destination and before onboarding, and the screens' own error states handle an unknown id, so there is no new navigator or shell test. Not checked on a device: an actual verified App Link and a scanned QR code (needs the domain, ticket 14).
- 2026-11-29: Review: neither reviewer found a documented-standard breach. Judgement calls left for later: the names `FixtureLinks`, `FixtureLinkViewModel` and `FixtureLinkEvent` now cover all four kinds (a wide rename); the repeated `FixtureLinks(host = null, sharingEnabled = false)` default in three ViewModels (a `Disabled` constant would remove it); a `LinkTarget` type if a fifth kind appears.
