---
status: ready-for-human
blocked_by: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 13, 14]
---

# 15: Turn the new sharing flags on at store launch

**What to build:** once both store listings are public and the links site is live (Fixture sharing tickets 07 and 10), switch `ratingHistoryShareEnabled`, `leagueTableShareEnabled` and `teamShareEnabled` on for `beta` and `prod`, in one place, like `fixtureSharingEnabled`.

**Blocked by:** 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 12, 13, 14

- [ ] Each flag is on for `beta` and `prod`
- [ ] Each share is tried on a device through the share sheet in WhatsApp, mail and SMS on both platforms, and the QR code is scanned from a shared image and the map link tapped in each messenger
- [ ] Tickets' manual checks from the spec's Testing Decisions are done

## Comments

- 2026-11-29: At the owner's request all four flags (`fixtureSharingEnabled`, `ratingHistoryShareEnabled`, `leagueTableShareEnabled`, `teamShareEnabled`) are now `true` in every build, ahead of the store listings. `linksHost` is still null, so shares carry no link or QR code until the domain is set. The links page hides the App Store button until iOS is released. The device checks in the boxes above are still open, so the ticket stays `ready-for-human`.
