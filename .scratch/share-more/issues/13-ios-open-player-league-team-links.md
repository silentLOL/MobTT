---
status: resolved
blocked_by: [2, 6, 8, 10, 11]
---

# 13: iOS: open a Player, League or Team from a link

**What to build:** the same as ticket 12 on iOS: the Associated Domain handler pushes the screen onto the Home tab's stack and selects Home; the three shares carry their link.

**Blocked by:** 02, 06, 08, 10, 11

- [x] Opening each link selects Home and pushes the screen, also before onboarding is done; other URLs change nothing; unknown ids land on the error state
- [x] The three shares carry their link in text and QR code when `linksHost` is set, and none when it is null
- [x] Opening events logged with cold start or running (shell URL handling tests)
- [x] iOS build and tests pass (`docs/DEVELOPMENT.md`)

## Comments

- 2026-11-29: `FixtureLinkViewModel` now reads Fixture, Player, League and Team links (`KoinHelper.playerIdOfLink`, `leagueIdOfLink`, `teamIdOfLink`) and logs `player_link_opened`, `league_link_opened` or `team_link_opened` with cold or running start (catalog rows were added in ticket 12). `ShellScreen.openFromLink` selects Home and pushes the screen onto a fresh Home stack; a League opened from a link has no highlighted Team. The shell is shown without an onboarding gate, so links work before onboarding is done. Any other URL, including the reserved `/c/` and other hosts, is ignored (tested).
- 2026-11-29: The Rating history, League table and Team shares carry `link` (from `KoinHelper.playerLink`, `leagueLink`, `teamLink`): it ends the text (`String.endingWith`) and feeds the QR code in `ShareImage.render`. With `linksHost` null the link is nil, so text and image are as before. `ios-test.sh`: 307 tests passed.
- 2026-11-29: Not changed, deliberately: unknown ids reach the existing error state of each screen (their loading code is untouched); no shell test of `openFromLink` (a SwiftUI view, no seam). Not checked on a device: a real Associated Domain link or a scanned QR code (needs the domain, ticket 14).
- 2026-11-29: Review: one real finding, fixed (a doc comment left on the wrong declaration in `ShareSheetView.swift`). Judgement calls left for later: the `FixtureLink*` names now cover four kinds (the same wide rename as on Android); `openFromLink` takes `some Hashable`; `link` is a defaulted `var` on the three share structs; the three analytics methods differ only by event name.
