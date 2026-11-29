---
status: ready-for-agent
blocked_by: [1]
---

# 07: Android: share a League's table

**What to build:** a Share button on the League screen's table section shares an image of the whole table (League name, rank, Team, results as the screen shows them, the date drawn, and the viewer's followed Team's row marked) with a short caption. Settle the name of a League's table first: use the screen's own label and add it to `GLOSSARY.md` under Competition. The Player ranking is not part of this share. See the spec's "League table share".

**Blocked by:** 01

- [ ] The name of a League's table is added to `GLOSSARY.md` (the screen's own label) and used in code, strings and analytics
- [ ] `AppConfig` carries `leagueTableShareEnabled`: on for `deb` and `dev`, off for `beta` and `prod` until 15
- [ ] The Share button sits where the spec puts it, shown only when the section is in its Content state (never Loading, Error or Empty); platform share icon, 48dp touch target, announced as "Share League table"
- [ ] Tapping it logs `league_table_share_tapped` (catalog row in `docs/ANALYTICS.md` first) and sends a one-off event carrying the share content (ViewModel test; with the flag off the state says it can't be shared)
- [ ] The image card follows the spec, drawn through the generic helper in the light style, one image whatever the content size
- [ ] A short caption in the app's language names what is shared; the share text builder is tested in English and German with and without each optional part
- [ ] Roborazzi previews for a small and a large table and with a marked Team row, in light, dark and large text
- [ ] Strings added in English and German and pushed to Loco
- [ ] `./gradlew check` passes
