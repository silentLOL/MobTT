---
status: ready-for-agent
blocked_by: [1, 5, 7, 9, 11]
---

# 12: Android: open a Player, League or Team from a link

**What to build:** on Android the verified App Link filter covers `/p/`, `/l/` and `/t/`; an incoming link, cold start or running, leaves the back stack as Home with that screen on top, even before onboarding is done. The Rating history, League table and Team shares carry their link (text ends with it, QR code on the image). One opening event per kind is logged with cold start or already running (catalog row first). See the spec's links decisions and ticket 05 of Fixture sharing for the pattern.

**Blocked by:** 01, 05, 07, 09, 11

- [ ] App Link intent filter covers the three new path prefixes; opening each lands on Home with that screen on top
- [ ] Works before onboarding is done; a URL that isn't such a link changes nothing; an unknown id lands on the screen's existing error state
- [ ] The three shares carry their link in text and QR code when `linksHost` is set, and none when it is null
- [ ] Opening events `player_link_opened`, `league_link_opened`, `team_link_opened` logged with cold start or running (`BackStackGlobalNavigator` and shell ViewModel tests)
- [ ] `./gradlew check` passes
