---
status: ready-for-agent
blocked_by: [2, 7]
---

# 08: iOS: share a League's table

**What to build:** the same as ticket 07 on iOS, using the glossary name settled there.

**Blocked by:** 02, 07

- [ ] `AppConfig` carries `leagueTableShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [ ] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 44pt touch target, announced as "Share League table"
- [ ] Tapping it logs `league_table_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [ ] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [ ] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [ ] Previews for a small and a large table and with a marked Team row, in light, dark and large text
- [ ] Strings added in English and German and pushed to Loco
- [ ] iOS build and tests pass (`docs/DEVELOPMENT.md`)
