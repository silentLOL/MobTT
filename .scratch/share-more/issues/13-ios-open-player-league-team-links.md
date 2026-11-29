---
status: ready-for-agent
blocked_by: [2, 6, 8, 10, 11]
---

# 13: iOS: open a Player, League or Team from a link

**What to build:** the same as ticket 12 on iOS: the Associated Domain handler pushes the screen onto the Home tab's stack and selects Home; the three shares carry their link.

**Blocked by:** 02, 06, 08, 10, 11

- [ ] Opening each link selects Home and pushes the screen, also before onboarding is done; other URLs change nothing; unknown ids land on the error state
- [ ] The three shares carry their link in text and QR code when `linksHost` is set, and none when it is null
- [ ] Opening events logged with cold start or running (shell URL handling tests)
- [ ] iOS build and tests pass (`docs/DEVELOPMENT.md`)
